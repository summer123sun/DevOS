# DevOS API 草案

来源：`DevOS-02-设计文档 V1.0（2026-12-23 修订）`第 3 章表 3-3 / 表 3-4、`DevOS-04-界面原型文档`表 1-2。状态：**已确认（2026-12-24）**，Q1～Q10 按建议默认执行；P1 已实现 API-01～06、G-01、G-09；P2～P6 已实现 M2（API-07～15、G-05、G-06）、M6（API-29～31、G-10、G-11）、M7（API-32～34、API-43～46）、M8（API-35～39、API-47、API-48），细节见 5.1 节；M3/M4/M5（API-16～28、API-40～42、G-02～G-04、G-07、G-08）待队友 B 实现。

## 1. 通用约定

- 基础路径：`/api`（版本前缀 `/api/v1` 预留，本期直接用 `/api`）。
- 请求/响应：`application/json; charset=utf-8`；ID 为 19 位雪花 ID，JSON 中**以字符串传输**。
- 字段命名：接口 DTO 一律 camelCase；数据库 snake_case 映射。时间：`yyyy-MM-dd HH:mm:ss`（UTC+8）；日期：`yyyy-MM-dd`。
- 鉴权：除 `POST /api/auth/register`、`POST /api/auth/login`、`GET /api/health` 外均需 `Authorization: Bearer <token>`（JWT HS256，2 小时，不自动续期）。
- 归属校验：服务端从 JWT 取 `userId`，不信任前端传入的 userId；按“主键 + user_id”查询，查不到返回 `40301`（不区分不存在与无权）。`/api/admin/**` 需 `role=1`（ADMIN）。

### 1.1 统一响应结构

```json
{
  "code": 0,
  "message": "成功",
  "data": {},
  "traceId": "a1b2c3d4",
  "timestamp": "2026-12-23 21:30:00"
}
```

分页 `data`：`{ "records": [], "total": 0, "page": 1, "size": 10 }`；查询参数 `page`（从 1 起）、`size`（默认 10，上限 100）、`sort`（形如 `createdAt,desc`，服务端字段白名单校验）。

### 1.2 业务状态码

| code | 含义 | 前端处理 |
| --- | --- | --- |
| 0 | 成功 | 按 data 渲染 |
| 40001 | 参数校验失败 | 定位到表单项 |
| 40101 | 未登录或凭证过期 | 清本地 token，跳转登录并带 `?redirect=` |
| 40301 | 无权访问该资源 | 提示“资源不存在或无权访问” |
| 40401 | 资源不存在 | 返回列表页 |
| 40901 | 状态冲突（非法流转 / 并发修改 / 重名） | 提示刷新后重试 |
| 42901 | 请求过于频繁 | 提示稍后再试 |
| 50001 | 服务内部错误 | 兜底提示 + traceId |
| 50301 | 外部依赖不可用（AI 超时 / 未配置） | 降级说明 |

### 1.3 并发与幂等

- 创建类：唯一索引兜底（`uk_project_user_name`、`uk_tag_user_name`），冲突转 `40901`。
- 更新类：`version` 乐观锁，影响行数 0 → `40901`。
- 状态流转：事务内 `SELECT ... FOR UPDATE` 后判断；非法流转 `40901`。
- 限流：AI 问答与全局检索按用户 20 次/分钟，超限 `42901`（Redis 不可用时单机计数）。
- 写接口可选请求头 `Idempotency-Key`（3 分钟内重复请求返回首次结果；未携带则退化为唯一索引 + 乐观锁）。

### 1.4 实现补充约定（P1 落地）

- 业务错误统一返回 HTTP 200，业务结果由响应体 `code` 表达；仅 Spring Security 过滤器链的认证/授权失败返回 HTTP 401 / 403（响应体仍是统一结构，code 为 40101 / 40301）。前端拦截器同时判断 `code === 40101` 与 HTTP 401。
- 每个响应带 `X-Trace-Id` 响应头，与响应体 `traceId` 一致；`timestamp` 为 UTC+8 `yyyy-MM-dd HH:mm:ss`。
- P1 已实现：`POST /api/auth/register`、`POST /api/auth/login`、`POST /api/auth/logout`、`GET/PUT /api/user/profile`、`PUT /api/user/password`、`GET/PUT /api/user/settings`、`GET /api/health`。
- 注册成功返回 UserProfile；登录返回 `{token, expiresIn（秒，7200）, user}`；登录连续失败 5 次锁定 60 秒（内存计数，返回 42901）；登录失败统一 40101“账号或密码错误”。
- 请求校验失败 40001（返回首个字段错误文案）；重复用户名/邮箱 40901。

## 2. 接口清单（API-01～API-48 + 健康检查）

### M1 账户与认证

| 编号 | 方法 | 路径 | 说明 | 需求 |
| --- | --- | --- | --- | --- |
| API-01 | POST | `/api/auth/register` | 注册账号（username 4～20 位字母数字下划线、email、password；同步创建默认 user_setting） | FR-1.1 |
| API-02 | POST | `/api/auth/login` | 登录（账号为用户名或邮箱），签发 JWT；失败统一“账号或密码错误”，连续 5 次失败等 60 秒 | FR-1.1 |
| API-03 | POST | `/api/auth/logout` | 退出登录（前端清除凭证） | FR-1.1 |
| API-04 | GET | `/api/user/profile` | 查询当前用户资料（不含 password_hash） | FR-1.2 |
| API-05 | PUT | `/api/user/profile` | 修改昵称、简介、头像 URL | FR-1.2 |
| API-06 | PUT | `/api/user/password` | 修改密码（校验原密码） | FR-1.4 |

### M2 项目管理

| 编号 | 方法 | 路径 | 说明 | 需求 |
| --- | --- | --- | --- | --- |
| API-07 | GET | `/api/projects` | 分页查询项目（支持 status、keyword 筛选；默认按 last_active_at 倒序） | FR-2.1 |
| API-08 | POST | `/api/projects` | 创建项目（名称同用户唯一） | FR-2.1 |
| API-09 | PUT | `/api/projects/{id}` | 修改项目（含状态流转，乐观锁 version） | FR-2.1 |
| API-10 | DELETE | `/api/projects/{id}` | 删除项目（软删除；任务/日志逻辑级联；知识/代码/Bug 保留并解除项目关联） | FR-2.1 |
| API-11 | GET | `/api/projects/{id}/overview` | 项目概览：基本信息 + 关联数量（知识/代码/Bug/未完成任务）+ 最近活动 | FR-2.2 |
| API-12 | GET | `/api/projects/{id}/tasks` | 查询项目任务（支持 status、priority 筛选） | FR-2.3 |
| API-13 | POST | `/api/projects/{id}/tasks` | 新增任务 | FR-2.3 |
| API-14 | PATCH | `/api/tasks/{id}/status` | 流转任务状态，body `{ targetStatus }` | FR-2.3 |
| API-15 | GET | `/api/projects/{id}/events` | 查询项目开发日志（按 created_at 倒序） | FR-2.4 |

### M3 技术知识库

| 编号 | 方法 | 路径 | 说明 | 需求 |
| --- | --- | --- | --- | --- |
| API-16 | GET | `/api/knowledge` | 分页查询知识条目（categoryId、tagId、projectId、status、keyword 筛选） | FR-3.1 |
| API-17 | POST | `/api/knowledge` | 新建知识条目（标题≤120 字、正文非空；sourceType=1 手工/3 Bug 转化） | FR-3.1 |
| API-18 | PUT | `/api/knowledge/{id}` | 修改知识条目（含状态切换） | FR-3.1 |
| API-19 | GET | `/api/categories` | 查询知识分类树（含各分类条目数） | FR-3.2 |
| API-20 | POST | `/api/knowledge/{id}/tags` | 维护条目标签（全量替换/增删） | FR-3.2 |
| API-21 | POST | `/api/knowledge/{id}/link` | 关联项目或代码片段（写 knowledge_relation） | FR-3.3 |
| API-40 | GET | `/api/knowledge/{id}` | 知识详情（标题、正文、分类、标签、项目关联、状态及时间） | FR-3.1 / FR-3.2 |

### M4 代码资产库

| 编号 | 方法 | 路径 | 说明 | 需求 |
| --- | --- | --- | --- | --- |
| API-22 | GET | `/api/snippets` | 分页查询代码片段（language、tagId、keyword 筛选） | FR-4.1 |
| API-23 | POST | `/api/snippets` | 保存代码片段（正文≤200000 字符，空正文拒绝） | FR-4.1 |
| API-24 | POST | `/api/snippets/{id}/copy` | 记录复制次数并返回内容 | FR-4.3 |
| API-42 | GET | `/api/snippets/{id}` | 代码片段详情（标题、语言、代码正文、说明、项目、标签、copyCount） | FR-4.1 / FR-4.2 |

### M5 Bug 经验实验室

| 编号 | 方法 | 路径 | 说明 | 需求 |
| --- | --- | --- | --- | --- |
| API-25 | GET | `/api/bugs` | 分页查询 Bug 记录（projectId、status、keyword 筛选） | FR-5.1 |
| API-26 | POST | `/api/bugs` | 登记 Bug | FR-5.1 |
| API-27 | POST | `/api/bugs/{id}/solution` | 提交原因与解决方案（状态自动置已解决并写 resolved_at；流转状态） | FR-5.2 |
| API-28 | GET | `/api/bugs/{id}/similar` | 相似历史问题推荐（前 5 条） | FR-5.3 |
| API-41 | GET | `/api/bugs/{id}` | Bug 详情（现象、环境、错误信息、复现步骤、状态及解决方案；无方案时 solution=null） | FR-5.1 / FR-5.2 |

### M6 开发者记忆引擎

| 编号 | 方法 | 路径 | 说明 | 需求 |
| --- | --- | --- | --- | --- |
| API-29 | GET | `/api/search` | 全局检索（`q` 关键词、`type` 类型过滤、分页；按类型分组，仅当前用户） | FR-6.3 |
| API-30 | POST | `/api/links` | 新增内容关联（knowledge_relation） | FR-6.2 |
| API-31 | DELETE | `/api/links/{id}` | 解除内容关联 | FR-6.2 |

### M7 AI 助手

| 编号 | 方法 | 路径 | 说明 | 需求 |
| --- | --- | --- | --- | --- |
| API-32 | POST | `/api/ai/chat` | AI 问答（SSE 流式）。请求可带 `conversationId`；首次不传由服务端创建会话，元数据返回 `conversationId`；结束事件返回 `references[]`（sourceType/sourceId/title/snippet/route） | FR-7.1 |
| API-33 | POST | `/api/ai/summary` | 资料总结（选择一条或多条知识/项目日志/Bug，仅用所选内容） | FR-7.2 |
| API-34 | POST | `/api/ai/save` | 保存问答/总结结果为知识条目草稿（source_type=2；用户确认后调用） | FR-7.3 |
| API-43 | GET | `/api/ai/conversations` | 分页查询当前用户会话列表，按 updated_at 倒序 | FR-7.1 |
| API-44 | GET | `/api/ai/conversations/{id}` | 查询指定会话及其消息（校验归属） | FR-7.1 |
| API-45 | PATCH | `/api/ai/conversations/{id}` | 修改会话标题（1～100 字，仅本人） | FR-7.1 |
| API-46 | DELETE | `/api/ai/conversations/{id}` | 删除会话及其消息（Service 级联清理，仅本人） | FR-7.1 |

### M8 工作台与成长

| 编号 | 方法 | 路径 | 说明 | 需求 |
| --- | --- | --- | --- | --- |
| API-35 | GET | `/api/dashboard` | 工作台概览数据（仅 /dashboard 使用，一次聚合） | FR-8.1 |
| API-36 | GET | `/api/goals` | 查询学习目标与学习记录（含近 6 个月月度投入统计） | FR-8.2 |
| API-37 | POST | `/api/goals` | 新增或更新学习目标 | FR-8.2 |
| API-38 | GET | `/api/export` | 导出个人资料包（JSON，仅当前用户，不含 password_hash 等敏感字段） | FR-8.3 |
| API-47 | POST | `/api/learning-records` | 新增学习记录（goalId 可空、content、studyDate、durationMinutes） | FR-8.2 |
| API-48 | DELETE | `/api/learning-records/{id}` | 删除学习记录（仅本人） | FR-8.2 |

### 管理与其他

| 编号 | 方法 | 路径 | 说明 | 需求 |
| --- | --- | --- | --- | --- |
| API-39 | GET | `/api/admin/stats` | 管理员查看运行统计（ADMIN） | FR-1.4 / AC-09 |
| G-01（已确认 / 已实现） | GET | `/api/health` | 健康检查：`code=0`，data `{service, status:"UP", db:"UP"}`；数据库不可用返回 50301 | AC-09 |

## 3. 新增接口 DTO 与规则（设计文档表 3-4）

| 编号 | 请求参数 / 请求体 | 响应 data 主要字段 | 权限与业务规则 |
| --- | --- | --- | --- |
| API-40 | 路径 id | id、title、content、summary、category(id,name)、tags[](id,name,color)、projects[](id,name)、status、sourceType、sourceId、viewCount、createdAt、updatedAt | 登录；主键+userId 查询；无权/不存在 40301 |
| API-41 | 路径 id | id、title、environment、errorMessage、reproduceStep、status、projectId、projectName、happenedAt、resolvedAt、solution(cause,solution,refUrl,verified)、createdAt、updatedAt | 登录；无方案时 solution 为 null |
| API-42 | 路径 id | id、title、language、code、description、projectId、projectName、tags[](id,name,color)、copyCount、createdAt、updatedAt | 登录；主键+userId |
| API-43 | page、size | records[](id、title、model、messageCount、createdAt、updatedAt)、total、page、size | 仅当前用户；按 updated_at 倒序 |
| API-44 | 路径 id | id、title、model、createdAt、updatedAt、messages[](id、role、content、refs[](sourceType、sourceId、title、snippet、route)、createdAt) | 越权 40301 |
| API-45 | 路径 id；body `title`（非空 1～100 字） | id、title、updatedAt | 仅本人会话 |
| API-46 | 路径 id | id（已删除会话 ID） | 仅本人；级联清理 ai_message |
| API-47 | body：goalId（可空）、content（必填≤500 字）、studyDate（yyyy-MM-dd）、durationMinutes（≥0 整数） | id、goalId、content、studyDate、durationMinutes、createdAt | userId 取自 JWT；goalId 非空时校验目标存在且归属当前用户 |
| API-48 | 路径 id | id（已删除记录 ID） | 仅本人；无权 40301 |

## 4. 页面 ↔ 接口映射（界面原型文档表 1-2）

| 页面 | 路径 | 主要接口 |
| --- | --- | --- |
| 登录页 | `/login` | API-02（注册 API-01） |
| 工作台 | `/dashboard` | API-35 |
| 项目列表 | `/projects` | API-07（详情 API-11～15） |
| 知识详情 | `/knowledge/{id}` | API-40 / API-18 / API-19 / API-20 / API-21 |
| 代码资产 | `/snippets` | API-22 / API-42 / API-23 / API-24 |
| Bug 详情 | `/bugs/{id}` | API-41 / API-26 / API-27 / API-28（转知识走 API-17） |
| 全局检索 | `/search` | API-29 |
| AI 助手 | `/ai` | API-43～46 / API-32 / API-34 |
| 个人成长 | `/growth` | API-36 / API-37 / API-47 / API-48 / API-38 |

## 5. 附录 A：补充接口建议（需求有、48 条清单未列；**实施建议 / 待确认**）

不擅自扩大范围；以下为对照 FR 清单发现的缺口。**2026-12-24 确认：G-01、G-05、G-06、G-09、G-10、G-11 已实现；G-02～G-04、G-07、G-08 由队友 B 随 M3～M5 实现；G-12 暂不实现（头像先填 URL）。**

| 编号 | 方法 | 建议路径 | 依据需求 | 说明 |
| --- | --- | --- | --- | --- |
| G-01 | GET | `/api/health` | 设计 5.2 / AC-09 | 见第 2 节，健康检查 |
| G-02 | DELETE | `/api/knowledge/{id}` | FR-3.1 | 知识条目软删除（API-18 仅 UPDATE） |
| G-03 | PUT / DELETE | `/api/snippets/{id}` | FR-4.1 | 代码片段编辑与软删除（非 copy） |
| G-04 | PUT / DELETE | `/api/bugs/{id}` | FR-5.1 / FR-5.2 | Bug 编辑与软删除 |
| G-05（已实现） | PUT / DELETE | `/api/tasks/{id}` | FR-2.3 | 任务编辑与删除（API-14 仅状态流转） |
| G-06（已实现） | POST / PUT / DELETE | `/api/projects/{id}/events`、`/api/projects/{id}/events/{eventId}` | FR-2.4 | 开发日志新增/编辑/删除（Q3：仅手工日志可改删，系统事件 40901） |
| G-07 | POST/PUT/DELETE | `/api/categories`、`/api/categories/{id}` | FR-3.2 | 分类维护（API-19 仅查询） |
| G-08 | GET / POST / DELETE | `/api/tags`、`/api/tags/{id}` | FR-3.2 / FR-4.2 | 标签库查询/新建/删除（删除只解除关联） |
| G-09（已实现） | GET / PUT | `/api/user/settings` | FR-1.2 | 用户偏好（user_setting）读写；PUT 支持部分字段，非法值 40001 |
| G-10（已实现） | POST | `/api/admin/index/rebuild` | FR-6.4 | 管理员重建 memory_item 索引（ADMIN） |
| G-11（已实现） | GET | `/api/links?resourceType=&resourceId=` | FR-6.2 / 界面原型 | 查询某资源的关联列表（项目/知识详情页展示）；参数名以 resourceType/resourceId 为准 |
| G-12 | POST | `/api/files/avatar` | FR-1.2 | 头像上传（仅图片 ≤2MB；Q9 建议暂不做，先填 URL） |

## 5.1 实现补充说明（P2～P6 落地，2026-12-24）

> 记录 M2/M6/M7/M8 实际实现的接口细节，已由 `backend/target/smoke_m2_m8.py` 冒烟验证（109/109 通过，脚本不入库）。

- **M2 项目管理**
  - 项目状态机：`0 规划中 → 1 进行中 → 2 维护中 → 3 已归档 → 1 进行中`，其它流转返回 `40901`；进入 `3` 写 `archivedAt`，由 `3` 恢复为 `1` 时清空。
  - 删除项目（API-10）：软删除，名称改写为 `原名#del#{id}`（Q1），同步软删任务、置空知识/代码/Bug 的 `projectId`、清理关联与索引。
  - 任务状态机（API-14）：`0→{1,2,3}`、`1→{2,3}`、`2→{1}`、`3→{0}`；进入 `2` 写 `finishedAt`，状态变更写系统日志。
  - 开发日志（G-06）：新增/编辑/删除仅限手工日志（`eventType=0`）；`eventType=1/2/3` 为系统事件，编辑/删除返回 `40901`。
  - `GET /api/projects/{id}/overview`（API-11）返回 `{project, knowledgeCount, snippetCount, bugCount, openTaskCount, taskCount, recentEvents}`。
- **M6 全局检索与内容关联**
  - `GET /api/search?q=&type=&page=&size=&includeArchived=`（API-29）：顶层 `{total, took, query, groups[]}`；`groups[]` 每组 `{type, typeName, total, page, size, records[]}`，各类型独立分页；`records[]` 为 `{sourceType, sourceId, title, snippet（HTML 转义 + <mark> 高亮）, summary, hitField(title|keywords|content), route, score, updatedAt}`。
  - 可见性：知识草稿永不参与检索；归档默认不可见，`includeArchived=true` 时可见；单字查询降级 `LIKE`；`type` 支持 `project,knowledge,snippet,bug` 逗号多选。
  - `POST /api/links`（API-30）：`{srcType, srcId, dstType, dstId, relation}`，`relation` 取 `belong|related|solve|cite`（默认 `related`），重复关联 `40901`；`GET /api/links?resourceType=&resourceId=`（G-11）返回 `{id, relation, direction(src|dst), counterpartType, counterpartTypeName, counterpartId, counterpartTitle, counterpartRoute, createdAt}`；`DELETE /api/links/{id}`（API-31）。
  - `POST /api/admin/index/rebuild`（G-10，ADMIN）：返回 `{project, knowledge, snippet, bug, learningRecord, total}`，事务内先清空 `memory_item` 再按 5 类业务表重建。
- **M7 AI 助手（默认 `AI_PROVIDER=mock`）**
  - `POST /api/ai/chat`（API-32）：响应 `text/event-stream`，每个 `data:` 行为一个 JSON 事件：`{"type":"meta","conversationId":"...","messageId":"...","references":[{sourceType,sourceId,title,snippet,route}]}` → 若干 `{"type":"delta","content":"..."}`（28 字分片）→ `{"type":"done",...同 meta}`；异常时为 `{"type":"error","code":50301,"message":"..."}`。
  - 首次提问不传 `conversationId` 自动建会话；模型调用失败保留用户消息；检索 0 条返回固定“资料不足”文案且不调用模型；问题含 `#mock-timeout` 模拟模型不可用（error 50301）；单用户 20 次/分钟限流（42901）。
  - `POST /api/ai/summary`（API-33）：`{sourceType(knowledge|event|bug), sourceIds[], mode(summary|troubleshoot|organize)}`；`POST /api/ai/save`（API-34）：`{title, content, categoryId?, sourceMessageId?}`，写入 `knowledge_item(source_type=2, status=0)` 草稿并建索引。
  - API-43～46 会话管理：删除会话时服务级联清理 `ai_message`。
- **M8 工作台、成长与导出**
  - `GET /api/dashboard`（API-35）：`{stats{activeProjectCount, todoTaskCount, knowledgeCount, resolvedBugCount}, recentActivities[≤10]{objType, objId, title, summary, route, updatedAt}, goals[进行中], todoTasks[status<2]{id, projectId, projectName, title, priority, status, dueDate, overdue}, topSnippets[≤3]{id, projectId, title, language, description, copyCount}}`。
  - `GET /api/goals`（API-36）：`{goals[], records[], monthlyStats[近 6 个月]{month, totalMinutes, recordCount}, totalMinutes}`；`POST /api/goals`（API-37）有 `id` 更新否则新增，`status=1` 且未传 `progress` 时置 100。
  - `POST /api/learning-records`（API-47）：`{goalId?, content, studyDate?, durationMinutes?}`，写入 `memory_item(obj_type=5)` 并推动目标进度（每条 +10%，单调不减，上限 100）；`DELETE /api/learning-records/{id}`（API-48）同步删除索引。
  - `GET /api/export`（API-38）：直接返回附件 JSON（**不包 Result**），`Content-Disposition: attachment; filename="devos-{username}-{yyyyMMdd-HHmmss}.json"`；字段 `exportVersion, exportedAt, account, projects, tasks, events, knowledge, snippets, bugs（嵌套 solutions[]）, learningGoals, learningRecords`；不含 `password_hash`、`user_id` 与 token；BIGINT 主键字符串化、时间统一格式。
  - `GET /api/admin/stats`（API-39，ADMIN）：`{userCount, projectCount, knowledgeCount, snippetCount, bugCount, conversationCount, memoryItemCount, learningRecordCount}`。
- 前端详情路由约定（由队长统一维护 `frontend/src/router/index.ts`，队友只替换对应视图文件，不改路由）：
  - `/projects/:id` → name `project-detail` → `views/project/ProjectDetailView.vue`（已实现）
  - `/knowledge/:id` → name `knowledge-detail` → `views/knowledge/KnowledgeDetailView.vue`
  - `/snippets/:id` → name `snippet-detail` → `views/snippet/SnippetDetailView.vue`
  - `/bugs/:id` → name `bug-detail` → `views/bug/BugDetailView.vue`
  - 学习记录在 `/growth`；未匹配路径返回 `40401`。
- 知识↔项目关联双写（API-21 / API-30 / API-31）：`memory_link` 中涉及「知识(2) ↔ 项目(1)」的关联（无论方向与 relation 取值）在创建时同步把该知识的 `knowledge_item.project_id` 置为该 `projectId`（最近一次关联为准，一条知识只保留一个所属项目）；`DELETE /api/links/{id}` 解除关联后，若该知识与该项目的关联已无剩余，则把 `knowledge_item.project_id` 置 NULL。M2 项目概览 `knowledgeCount` 与 API-16 知识列表 `projectId` 筛选均以 `knowledge_item.project_id` 为准。API-21 请复用 M6 `MemoryLinkService.create(LinkCreateRequest)`（自带归属校验 40301、重复关联 40901、写入 `project_event` 内容关联日志与 `project.last_active_at` 刷新），不要自行直插 `memory_link`。
- API-19 分类 count 口径：每个分类节点的 `count` = 直接归属该分类（`category_id = 节点 id`）且 `deleted = 0` 的知识条目数（含草稿 0 / 已发布 1 / 归档 2），不含子分类，父节点不聚合子节点。
- Markdown 渲染约定（前端）：知识正文 / 开发日志 / Bug 解决方案按「先整体 HTML 转义，再做受限 Markdown 渲染（标题、粗体、斜体、行内代码、代码块、有序/无序列表、引用、仅 http/https 链接、段落与换行）」展示，严禁对原始文本直接 `v-html`。队友 B 先在 `views/knowledge/` 内自研轻量组件（不引依赖、不改 package.json 与公共文件）；队友 C 的 `components/MarkdownPreview.vue` 交付后由队长评估再统一替换（props 约定 `source: string`）。

## 5.2 M3～M5 实现补充说明（2026-12-29 实测；2026-12-31 按队友 B 的实读核对修正 3 处口径）

以下为队友 B 的 M3/M4/M5 后端经队长冒烟（`smoke_m3_m5.py` 157 项全通过）确认的口径。

- **M3 分类（API-19、G-07）**
  - `GET /api/categories` 返回树（最多三层）；节点字段 `{id, parentId, name, sortNo, count, createdAt, updatedAt, children[]}`，`count` 口径见 5.1。
  - `POST /api/categories`：`{name(≤50), parentId?(0=顶级), sortNo?}`；超过三层 `40001`，同父级重名 `40901`，父级/目标属于他人 `40301`；空名称 `40001`。
  - `PUT /api/categories/{id}`：字段不传不改，`parentId=0` 移到顶级；父分类不能是自身或其子分类（`40001`）。
  - `DELETE /api/categories/{id}`：递归删除自身与全部子分类，并把这些分类下未删除知识条目的 `category_id` 置 NULL，返回 `{id}`；跨用户或不存在 40301。
- **M3 标签（G-08）**
  - `GET /api/tags` 仅本人标签；`POST /api/tags`：`{name(≤30), color?(^#[0-9a-fA-F]{6}$, 默认 #2B5797)}`；重名 `40901`，颜色格式错 `40001`；`DELETE /api/tags/{id}` 仅解除 `knowledge_tag`/`snippet_tag` 关联，不删正文。
- **M3 知识（API-16～18、20、21、40、G-02）**
  - API-17：`title(≤120, 必填)`、`content(必填)`、`categoryId?`、`projectId?`、`status?(0/1/2)`、`sourceType?(1 手工/3 Bug 转化；2=AI 保存须走 API-34，否则 40001)`、`sourceId?(sourceType=3 必填)`、`keywords?`、`tagIds?[]`；`status` 不传默认 1，`sourceType=3` 默认 0；引用他人分类/项目/标签 `40301`。
  - API-16 筛选：`categoryId/tagId/projectId/status/keyword`；`sort` 仅支持 `updatedAt,desc`（默认）、`createdAt,desc`、`title,asc`、`viewCount,desc`，其它 `40001`；列表项不含正文。
  - API-40 详情：返回 `{id,title,content,summary,category,tags,projects,status,sourceType,sourceId,viewCount,keywords,version,createdAt,updatedAt}`，每次浏览 `viewCount+1`；`projects` 合并 `project_id` 与 `memory_link` 的项目关联去重。
  - API-18：必带 `version`，版本过期 `40901`，成功版本 +1；`categoryId=0`/`projectId=0` 表示置空，不传不改；`tagIds` 不传不改、空数组清空；`status` 任意切换（0/1/2）。
  - API-20 `POST /api/knowledge/{id}/tags`：`{tagIds[]}` 全量替换，空数组清空；标签须本人（`40301`）。
  - API-21 `POST /api/knowledge/{id}/link`：`{dstType(1 项目/2 知识/3 代码/4 Bug), dstId, relation?(belong|related|solve|cite, 默认 related)}`，源固定为当前知识（srcType=2）；内部复用 `MemoryLinkService.create`，双写规则见 5.1。
  - G-02 `DELETE /api/knowledge/{id}`：软删（`deleted=1`），清理 `knowledge_tag`、`memory_link`（src/dst 指向该知识）与 `memory_item` 索引；删除后详情返回 `40301`。
- **M4 代码片段（API-22～24、42、G-03）**
  - API-23：`title(≤150)`、`code(非空，≤200000 字符)`、`language?(java|sql|js|ts|vue|shell|text，默认 text，其它 40001)`、`description?(≤500)`、`projectId?`、`tagIds?[]`。
  - API-22 筛选 `language/tagId/keyword`；`sort` 支持 `updatedAt,desc`（默认）、`createdAt,desc`、`title,asc`、`copyCount,desc`；**列表不含代码正文**。
  - API-42 详情含 `code`、`copyCount`、`version`；API-24 `POST /api/snippets/{id}/copy` 返回 `{code, content, copyCount}`（`code` 与 `content` 同为正文，兼容文档字面），`copy_count+1`；**不刷新索引**（复制只递增 `copy_count`，索引文本 `search_text` 由标题+语言+说明+代码前 2000 组成，不含该字段）。
  - G-03 修改必带 `version`（过期 `40901`），`projectId=0` 清空归属；`DELETE /api/snippets/{id}` 软删并清 `snippet_tag`、索引与关联。
- **M5 Bug 记录（API-25～28、41、G-04）**
  - API-26：`title(≤200)`、`environment?(≤200)`、`errorMessage?`、`reproduceStep?`、`status?(0 待处理/1 排查中/2 已解决/3 已关闭，默认 0，越界 40001；登记时不校验相邻流转，相邻流转限制仅作用于 G-04 更新)`、`projectId?`、`happenedAt?(yyyy-MM-dd HH:mm:ss)`；返回 `hasSolution`。
  - API-25 筛选 `projectId/status/keyword`；`sort` 支持 `happenedAt,desc`（默认）、`createdAt,desc`、`updatedAt,desc`、`title,asc`；列表不含复现步骤与方案正文。
  - G-04 状态单向相邻流转 `0→1→2→3`，跳级/回退 `40901`；进入 `2` 写 `resolved_at`；修改必带 `version`（过期 `40901`）；`projectId=0` 清空归属。
  - API-27 `POST /api/bugs/{id}/solution`：`{cause?, solution?, refUrl?(≤255), verified?(0/1, 默认 0)}`，按 `bug_id` 1:1 upsert，提交后状态置 `2` 并写 `resolved_at`；已关闭（`3`）再提交 `40901`。
  - API-28 `GET /api/bugs/{id}/similar`：基于标题/错误信息提取词项（CJK 二元组 + 英文数字词）用 ngram 全文检索召回，返回前 5 条 `{id, title, environment, errorMessage, status, route("/bugs/{id}"), score, updatedAt}`，排除自身；评分 `score = MATCH AGAINST(boolean) × (标题命中 3 / 关键词命中 2 / 其他 1)`，排序 `score DESC, updated_at DESC`；检索不可用时降级返回空数组。
  - G-04 `DELETE /api/bugs/{id}`：软删并删 `bug_solution`、`memory_link`（src/dst 指向该 Bug）与索引。
- **检索联动（AC-06）**：M3/M4/M5 保存/删除/提交方案时同步 `memory_index.upsert/delete`（Bug 索引文本含标题、环境、错误信息、复现步骤与方案），全局检索与 AI 上下文据此按用户隔离召回；实测知识草稿不可检索、归档默认不可见、`includeArchived=true` 可见、单字降级 LIKE。

## 6. 附录 B：文档间待确认冲突

1. 交接包示例 `GET/PUT /api/users/me` 与设计文档 `GET/PUT /api/user/profile` 不一致 → 本草案以设计文档修订版为准。
2. 需求 FR-2.4 要求日志可编辑删除，数据库文档写“追加写，不提供修改接口” → 见 Q3。
3. 需求 FR-4.2“片段可设置分类”但无分类表/字段 → 见 Q5。
4. 需求表 5-1“学习目标完成时写入完成时间”但 `learning_goal` 无该列 → 见 Q4。
5. API-32 在需求中为“流式返回 + 元数据返回 conversationId + 结构化 references”，设计文档修订版补充了 SSE 与 API-43～46 会话管理 → 本草案按修订版实现。
