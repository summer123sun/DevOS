# DevOS 方案文档

依据：`DevOS-01-项目需求文档 V1.1`、`DevOS-02-设计文档 V1.0（修订）`、`DevOS-03-数据库设计文档 V1.0`、`DevOS-04-界面原型文档 V1.0`、`DevOS-AI开发执行交接包 V1.0`。

## 1. 项目现状检查

| 项 | 结论 |
| --- | --- |
| 仓库 | 本目录为新建 Git 仓库（`main` / `dev` 分支），此前无代码，仅有 5 份基线文档 |
| 前端 | 无；基线：Vue 3 + TS + Vite 5 + Vue Router 4 + Pinia 2 + Element Plus 2 + Axios |
| 后端 | 无；基线：Java 21 + Spring Boot 3.2 + Spring Security 6 + JWT + MyBatis-Plus 3.5 |
| 数据库 | 本机 MySQL 8.0.44 可用，`devos` 库已按 `database/schema.sql` 建好 19 张表 |
| AI | 用户确认先用 Mock 模式（可替换 `AiService` 实现） |
| 缺失信息 | 无现成代码、无服务器环境、无真实模型 Key（本期 Mock 不阻塞） |

## 2. 需求拆分与追踪

| 模块 | 功能编号 | 主要接口 | 数据表 | 验收项 |
| --- | --- | --- | --- | --- |
| M1 账户与认证 | FR-1.1～1.4 | API-01～06（+ 补充：偏好设置） | user、user_setting | AC-01 |
| M2 项目管理 | FR-2.1～2.4 | API-07～15（+ 补充：任务/日志维护） | project、project_task、project_event | AC-02 |
| M3 技术知识库 | FR-3.1～3.4 | API-16～21、API-40（+ 补充：删除/分类/标签） | knowledge_item、knowledge_category、tag、knowledge_tag、memory_link | AC-03 |
| M4 代码资产库 | FR-4.1～4.4 | API-22～24、API-42（+ 补充：编辑/删除） | code_snippet、snippet_tag | AC-04 |
| M5 Bug 经验实验室 | FR-5.1～5.4 | API-25～28、API-41 | bug_record、bug_solution | AC-05 |
| M6 记忆引擎 | FR-6.1～6.4 | API-29～31（+ 补充：关联查询、索引重建） | memory_item、memory_link | AC-06 |
| M7 AI 助手 | FR-7.1～7.4 | API-32、API-33、API-34、API-43～46 | ai_conversation、ai_message | AC-07 |
| M8 工作台与成长 | FR-8.1～8.4 | API-35～38、API-47、API-48 | learning_goal、learning_record | AC-08 |
| 部署与健康检查 | 第 7、8 章 | 补充：GET /api/health | — | AC-09 |

需求有、但设计文档 48 条接口清单未覆盖的接口统一列在 [api.md](api.md) 附录 A（标记“实施建议/待确认”），不擅自扩范围；确认后按阶段实现。

## 3. 系统架构

前后端分离 + 模块化单体。浏览器 SPA 通过 `/api` 访问无状态 REST 服务，JWT 完成身份传递，所有归属校验在服务端完成。

```mermaid
flowchart LR
  subgraph 浏览器
    FE[Vue 3 SPA<br/>Router / Pinia / Element Plus]
  end
  subgraph 接入层
    NG[Nginx 或 Vite dev 代理<br/>静态资源 + /api 反向代理]
  end
  subgraph 应用层["Spring Boot 3 应用（单体）"]
    direction TB
    SEC[JwtAuthenticationFilter + UserContext]
    M1[M1 account]
    M2[M2 project]
    M3[M3 knowledge]
    M4[M4 snippet]
    M5[M5 bug]
    M6[M6 memory]
    M7[M7 ai]
    M8[M8 growth]
    COM[common：Result / BizException / GlobalExceptionHandler]
  end
  subgraph 数据层
    DB[(MySQL 8.0 devos)]
    RD[(Redis 可选)]
    FS[本地文件：头像/导出包]
  end
  subgraph 外部
    LLM[大模型服务<br/>Mock / OpenAI 兼容]
  end

  FE --> NG --> SEC --> M1 & M2 & M3 & M4 & M5 & M6 & M7 & M8
  M1 & M2 & M3 & M4 & M5 & M6 & M8 --> DB
  M6 --> DB
  M7 --> M6
  M7 --> LLM
  M2 & M3 & M4 & M5 --> M6
  M8 --> FS
```

### 3.1 后端分层与包结构

单模块 Maven 工程，`com.devos` 根包：

```text
com.devos
├─ common/        # Result、BizException、ErrorCode、PageResult、工具类
├─ config/        # Security、Cors、MybatisPlus、Redis、AiClient 配置
├─ security/      # JwtUtil、JwtAuthenticationFilter、UserContext(ThreadLocal)
└─ module/
   ├─ account/    # M1：controller / service / mapper / entity / dto
   ├─ project/    # M2
   ├─ knowledge/  # M3
   ├─ snippet/    # M4
   ├─ bug/        # M5
   ├─ memory/     # M6
   ├─ ai/         # M7
   └─ growth/     # M8
resources/
├─ application.yml
└─ mapper/        # MyBatis XML：检索、统计、批量更新
```

- Controller 只做参数接收、`@Valid` 校验与响应封装；Service 承载业务规则、事务与归属校验；Mapper 基于 MyBatis-Plus。
- 跨模块只通过 Service 接口调用，不跨模块操作 Mapper。现有三处跨模块调用：内容保存后更新 M6 索引、项目概览统计关联数量、M7 问答取 M6 上下文。
- 归属校验统一在 Service 层：按 `主键 + user_id` 查询，查不到统一返回 40301。

### 3.2 关键机制

- **认证**：JWT（HS256，2h，载荷含 userId/username，不含敏感信息），存在 localStorage，`Authorization: Bearer <token>`；过滤器写入 `UserContext`，请求结束清理。
- **状态机**：project 0→1→2→3→1；task 0/1→1/2/3，取消与重开为受控动作；bug 0→1→2→3 单向；非法流转 40901。
- **并发**：`version` 乐观锁 + `deleted` 逻辑删除；唯一索引兜底重名；状态流转行锁；可选 `Idempotency-Key`（3 分钟，Redis 不可用时降级为单机）。
- **记忆索引**：`memory_item` 保存 objType/objId/title/summary/keywords/searchText，`FULLTEXT ... WITH PARSER ngram`（token size 2）；事务提交后更新，失败记录待重试（补偿任务每 10 分钟）；检索权重：标题 3 / 标签 2 / 正文 1，必要时沿 `knowledge_relation` 做一层扩展。
- **业务关联 vs 记忆关联**：`knowledge_relation` 是业务资源关联的逻辑名，沿用 `memory_link` 的多态字段（src_type/src_id/dst_type/dst_id/relation）落地业务资源关联（项目/知识/代码/Bug 多态）；`memory_link` 不用于 `memory_item` 之间的物理关联（记忆关系由检索动态计算）。不新增物理表（保持 19 张表）。
- **AI**：`AiService` 接口 + `MockAiService`（默认）。流程：识别用户→检索本人资料（最多 8 条、单条截断 800 字）→拼接带来源编号的上下文→调用模型（SSE）→返回 conversationId + references。检索无结果直接返回“资料不足”，不调用模型；超时/未配置返回 50301；结果必须用户编辑确认后经 API-34/API-17 保存为知识草稿。
- **降级**：AI、缓存（无 Redis 时本地 Caffeine 60s 或直查）、全文索引（降级 LIKE）任一不可用不影响基础 CRUD 与搜索。
- **安全**：BCrypt(10)；登录失败统一文案；日志脱敏（密码/令牌/密钥）；Markdown 前端白名单渲染、服务端过滤脚本标签；排序字段白名单。

## 4. 前端目录结构（建议，P1 开始落地）

```text
frontend/src/
├─ api/          # 按模块封装的请求函数 + 统一拦截器
├─ components/   # MarkdownPreview、TagSelector、EmptyState、Pagination 等
├─ layouts/      # 左侧导航 212px + 顶栏 56px 的后台布局
├─ router/       # 路由表 + 登录守卫（未登录跳 /login?redirect=）
├─ stores/       # user（登录态）、dict（枚举字典）、ui
├─ views/        # dashboard、project、knowledge、snippet、bug、search、ai、growth、account
├─ types/        # 与 API DTO 对齐的 TS 类型（camelCase）
└─ assets/       # 样式与色板（主色 #2B5797 等）
```

布局与交互以《界面原型文档》为准：9 个页面（/login、/dashboard、/projects、/knowledge/{id}、/snippets、/bugs/{id}、/search、/ai、/growth），筛选条件写入 URL，删除一律二次确认，列表覆盖加载中/有数据/空数据/出错四态。

## 5. 与交接包目录建议的差异

| 项 | 交接包建议 | 本仓库方案 | 理由 |
| --- | --- | --- | --- |
| 后端包名 | `com.devos.project` 等平铺 | `com.devos.module.<模块>` | 与设计文档表 2-1 一致 |
| 用户资料接口 | `/api/users/me` | `/api/user/profile` | 以设计文档（修订版）为准；差异记入 api.md 待确认 |
| 关系表 | knowledge_relation 独立物理表 | 复用 memory_link 多态字段 | 数据库设计文档修订版明确：19 张表不变 |
| 接口新增 | — | API-40～48（详情、会话管理、学习记录） | 设计文档修订版新增 |
