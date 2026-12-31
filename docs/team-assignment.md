# DevOS 团队分工与协作约定

版本：2026-12-24（P1 完成后）　适用：队长 + 队友 B + 队友 C
基线：[architecture.md](architecture.md)、[database.md](database.md)、[api.md](api.md)、[plan.md](plan.md)、[setup.md](setup.md)

## 1. 角色与模块归属

| 成员 | 角色 | 负责模块 | 后端目录（backend/src/main/java/com/devos） | 前端目录（frontend/src） | 验收项 |
| --- | --- | --- | --- | --- | --- |
| 队长（项目负责人，主控 AI 协助） | 架构、认证、项目、记忆、AI、成长、数据库、集成部署 | M1 账户认证（已完成）、M2 项目管理、M6 记忆引擎（索引/搜索/关联）、M7 AI 助手后端、M8 工作台/成长/导出后端 | `common`、`config`、`security`、`module/account`、`module/project`、`module/memory`、`module/ai`、`module/growth`、`resources/mapper` 公共 SQL | `layouts/`、`router/`、`stores/`、`api/request.ts`、`api/user.ts`、`views/account/`（已交付基座） | AC-01、AC-02、AC-06、AC-07、AC-08、AC-09 |
| 队友 B（知识资产负责人） | 技术知识库、代码资产库、Bug 经验实验室 全栈 | M3 技术知识库、M4 代码资产库、M5 Bug 经验实验室 | `module/knowledge/**`、`module/snippet/**`、`module/bug/**`、`resources/mapper/knowledge|snippet|bug*.xml` | `views/knowledge/`、`views/snippet/`、`views/bug/`、`api/knowledge.ts`、`api/snippet.ts`、`api/bug.ts` | AC-03、AC-04、AC-05 |
| 队友 C（前端体验负责人） | 前端界面与交互、智能页面 | 前端公共组件、全局搜索页、AI 助手页、工作台、个人成长页（后端接口由队长提供） | 不改后端（发现接口问题提给队长） | `components/`、`views/search/`、`views/ai/`、`views/dashboard/`、`views/growth/`、`assets/styles/`、`api/search.ts`、`api/ai.ts`、`api/dashboard.ts`、`api/goal.ts`、`api/types.ts`（补充类型） | AC-06（前端）、AC-07（前端）、AC-08（前端） |

> 边界原则：每个人只改自己的目录；公共文件（`pom.xml`、`application.yml`、`SecurityConfig`、`MybatisPlusConfig`、`UserContext`/`JwtUtil`、`router/index.ts`、`stores/`、`api/request.ts`、`layouts/`、`docs/api.md`、`database/schema.sql`）改动前先在该模块完成并同步说明，能交队长改的由队长改。

## 2. 现成基座（P1 已交付，可直接在此基础上开发）

### 2.1 后端

- 工程：`backend/`（Spring Boot 3.3.5 + Java 21 + MyBatis-Plus 3.5.9 + Spring Security + JWT jjwt 0.12.6 + MySQL 8，包名 `com.devos`）。
- 已有：统一响应 `Result`、`ErrorCode`、`BizException`、`GlobalExceptionHandler`、`PageResult`、`TraceIdFilter`（MDC traceId）、`JwtUtil`、`JwtAuthenticationFilter`、`UserContext`（`UserContext.requireUserId()` 取当前用户）、`JacksonConfig`（时间格式）、`MybatisPlusConfig`（`@MapperScan("com.devos.module.**.mapper")` + 分页插件）。
- M1：`module/account/**` 已实现注册、登录、登出、资料、改密、偏好、`/api/health`；`User`/`UserSetting` 实体与 Mapper 可参考写法。
- M6：`module/memory/service/MemoryIndexService` 已提供 `upsert(userId, objType, objId, title, summary, keywords, searchText)` 与 `delete(userId, objType, objId)`，常量 `OBJ_PROJECT=1 / OBJ_KNOWLEDGE=2 / OBJ_SNIPPET=3 / OBJ_BUG=4 / OBJ_LEARNING_RECORD=5`。**保存业务数据后调用 upsert，删除后调用 delete（try-catch 后打日志，不阻塞主流程）。**
- 状态：`mvn test` 6/6 通过；`mvn package` 成功；M1 接口冒烟 32/32 通过；`/api/health` 返回 `code:0`。
- 新模块写法约定：`module/<name>/{controller,service,mapper,entity,dto,vo}`；Controller 只做校验与包装，Service 写业务与归属校验，Mapper 继承 `BaseMapper<T>`。
- 归属校验模板：`UserContext.requireUserId()` 取 userId；列表查询必须 `.eq(Entity::getUserId, userId)`；按主键读/改/删用 `id + user_id` 查询，查不到抛 `new BizException(ErrorCode.FORBIDDEN)`（40301），不得先查再比对。
- 错误码：40001 参数校验；40101 未登录/凭证过期；40301 无权/不存在；40901 冲突；42901 过频；50001 服务错误；50301 外部依赖不可用。
- 返回给前端的实体：ID 用 `@JsonSerialize(using = JsonSerializer 的 ToStringSerializer.class)` 转字符串（参考 `UserProfileVO`）；时间 `yyyy-MM-dd HH:mm:ss`；DTO 字段 camelCase。
- 分页：`PageResult<>(records, total, page, size)`；`page` 从 1 开始，`size` 默认 10、上限 100（服务端 clamp）。
- 常用注释与中文提示需保留 UTF-8 编码；雪花 ID 由 MyBatis-Plus `@TableId(type = IdType.ASSIGN_ID)` 自动生成，不要用数据库自增。

### 2.2 前端

- 工程：`frontend/`（Vue 3 + TS + Vite 5 + Vue Router 4 + Pinia 2 + Element Plus 2 + Axios）。
- 已有：`api/request.ts`（拦截器：自动带 `Authorization: Bearer`、统一解包 `data`、40101 清 token 跳登录、错误 ElMessage 提示）；`stores/user.ts`；`router/index.ts`（路由与登录守卫已配好，占位页已建好，后续替换为真实页面，**path 与 name 不变**：dashboard / projects / knowledge / snippets / bugs / search / ai / growth / settings）；`layouts/MainLayout.vue`（侧栏 212px + 顶栏 56px + 顶栏用户下拉）；登录/注册/设置页已可用。
- 约定：接口函数写在各自 `api/<module>.ts` 中，返回已解包的数据并带 TS 类型；所有接口走 `/api` 前缀（Vite 代理到 8080）；本地 token 键名 `devos_token`。
- 视觉规范（界面原型文档 9.2）：主色 #2B5797，辅助 #EAF1FB / #F5F7FA，成功 #2E7D4F，警示 #C07000，危险 #B4483F；字体 Microsoft YaHei / Segoe UI；卡片圆角 10px、按钮 7px；状态用胶囊标签且不只依赖颜色；列表覆盖加载中/有数据/空/出错四态；删除一律二次确认；筛选条件写入 URL。

### 2.3 启动方式

见 [setup.md](setup.md) 第 4 节（数据库 `devos` 已建好 19 张表；后端 8080、前端 5173；`JWT_SECRET` 每次启动前 export）。

## 3. 队友 B 任务书：M3 / M4 / M5（全栈）

分支：`feature/knowledge-assets`（从 `dev` 切出）。依赖：公共基座与 `MemoryIndexService` 已就绪。

### 3.1 后端交付清单

| 模块 | 接口 | 说明 |
| --- | --- | --- |
| M3 知识库 | API-16 GET `/api/knowledge`（categoryId/tagId/projectId/status/keyword 筛选 + 分页） | 列表需带标签与分类简明信息（按需） |
| | API-17 POST `/api/knowledge` | 标题 ≤120 字、正文非空（空正文 40001）；`summary` 自动截取正文前 300 字；默认 `status=1`（AI 保存的草稿走 sourceType=2/status=0）；`sourceType` 支持 1 手工 / 3 Bug 转化（sourceId=bugId） |
| | API-18 PUT `/api/knowledge/{id}` | 含状态切换（0/1/2）、乐观锁 version 冲突 40901 |
| | API-40 GET `/api/knowledge/{id}` | 返回 DTO 字段见 api.md 第 3 节：category(id,name)、tags[]、projects[]、status、sourceType、sourceId、viewCount 等；`id+userId` 查询，无权 40301；浏览时可累加 viewCount（可选） |
| | API-19 GET `/api/categories` | 分类树（含条目数）；最多三层 |
| | API-20 POST `/api/knowledge/{id}/tags` | 维护条目标签（body 传 tagIds 全量替换；标签须属于当前用户；不存在可自动创建由你定，需已在 api.md 注明） |
| | API-21 POST `/api/knowledge/{id}/link` | 关联项目/代码/Bug：复用 M6 MemoryLinkService.create(LinkCreateRequest)（写 memory_link + 项目事件 + 知识↔项目时双写 knowledge_item.project_id）；src=知识，dst=目标，relation=related/belong/solve/cite；目标必须存在且归属当前用户，否则 40301；重复关联 40901 |
| | 补充 G-02 DELETE `/api/knowledge/{id}` | 逻辑删除（deleted=1），同时 `MemoryIndexService.delete`、清理 knowledge_tag / memory_link（或标记）；清理 `memory_link` 中 src/dst 为该知识的关联 |
| | 补充 G-07 POST/PUT/DELETE `/api/categories`、`/api/categories/{id}` | 分类维护；删除分类时把条目的 category_id 置空 |
| | 补充 G-08 GET `/api/tags`、POST `/api/tags`、DELETE `/api/tags/{id}` | 标签库；删除只解除 knowledge_tag / snippet_tag 关联，不删正文（FK 级联已保证） |
| M4 代码库 | API-22 GET `/api/snippets`（language/tagId/keyword 筛选 + 分页） | 关键词覆盖标题、说明、正文 |
| | API-23 POST `/api/snippets` | 代码正文非空且 ≤200000 字符；language 受控词表 java/sql/js/ts/vue/shell/text（非法 40001）；可选 projectId 校验归属 |
| | API-24 POST `/api/snippets/{id}/copy` | `copy_count+1` 并返回 `{code, content, copyCount}`（返回内容以便粘贴） |
| | API-42 GET `/api/snippets/{id}` | 详情（含 tags[]、projectName、copyCount）；`id+userId` |
| | 补充 G-03 PUT/DELETE `/api/snippets/{id}` | 编辑与逻辑删除（同步索引与标签） |
| | 标签 | 保存时可带 tagIds 写 snippet_tag；筛选用交集（language + tag） |
| M5 Bug 实验室 | API-25 GET `/api/bugs`（projectId/status/keyword 筛选 + 分页） | |
| | API-26 POST `/api/bugs` | 登记：标题必填、环境/错误信息/复现步骤可选（缺复现步骤给温和提示但允许）；status 默认 0；可选 projectId 校验归属；写入后 `MemoryIndexService.upsert`（标题+错误信息+环境）与相似预处理 |
| | API-27 POST `/api/bugs/{id}/solution` | upsert `bug_solution`（cause/solution/refUrl/verified）；提交后状态置 2（已解决）并写 `resolved_at`；1:1（uk_bug_solution_bug）；状态单向 0→1→2→3，非法流转 40901 |
| | API-28 GET `/api/bugs/{id}/similar` | 用标题+错误信息全文检索 `memory_item`（`MATCH(search_text) AGAINST(? IN BOOLEAN MODE)`，obj_type=4，排除自身，限 5 条）；无匹配返回空数组 |
| | API-41 GET `/api/bugs/{id}` | 详情：solution 未提交时为 null；`id+userId` |
| | 补充 G-04 PUT/DELETE `/api/bugs/{id}` | 编辑与逻辑删除（同步索引/级联） |
| | 转知识 | 不新增接口：前端用 API-17 提交 `sourceType=3, sourceId=bugId`（草稿态 status=0） |

### 3.2 前端交付清单

- `views/knowledge/`：列表（分类树侧栏 + 标签筛选 + 关键词 + 分页）与详情页 `views/knowledge/KnowledgeDetailView.vue`（路由 `/knowledge/:id`，三栏：分类树 / Markdown 正文（按 2026-12-24 决策：自研「先 HTML 转义再做受限 Markdown 渲染」组件，不引依赖，详见 api.md 5.1 与本文第 7 节 D2）/ 右侧标签、关联项目、状态操作）；支持新建/编辑/删除（二次确认）、标签管理、关联项目。
- `views/snippet/`：左右布局（左侧列表按语言筛选分组，右侧等宽字体代码预览，右上角复制按钮调用 API-24 并提示“已复制”）+ 新建/编辑/删除、关联项目与标签；详情页 `views/snippet/SnippetDetailView.vue`（路由 `/snippets/:id`）。
- `views/bug/`：列表（按项目、状态筛选）+ 详情页 `views/bug/BugDetailView.vue`（路由 `/bugs/:id`，现象—排查—原因—方案四段 + 右侧状态面板 + 相似问题列表 + “转为知识条目”按钮走 API-17）。
- `api/knowledge.ts`、`api/snippet.ts`、`api/bug.ts` 及对应 TS 类型。

### 3.3 验收与测试（AC-03 / AC-04 / AC-05）

- 单元/接口测试至少覆盖：标题超 120 拒绝、空正文拒绝、代码超 20 万字符拒绝、标签删除后正文仍在、跨用户读/改/删/关联均 40301、`/knowledge/{id}` 未登录 401、无权限 40301、Bug 解决后 status=2 且 resolved_at 非空、相似问题返回 ≤5。
- 前端 `npm run build` 通过；提交前在本机与登录态下点通主要路径（可用队友自测的 dev 账号，不要提交测试账号）。
- 完成后按交接包第 13 节格式提交汇报，并更新 `docs/api.md`（若有新增/变更字段）。

## 4. 队友 C 任务书：前端体验与智能页面

分支：`feature/frontend-ai`（从 `dev` 切出）。后端依赖（队长交付）：M2 API-07/11 等（P2）；M6 API-29～31（P4）；M7 API-32～34、43～46（P5）；M8 API-35～38、47、48（P6）。接口契约以 `docs/api.md` 为准，可按契约先写页面与类型，接口连通后联调。

### 4.1 优先做（不依赖后端就绪）

- `components/`：`MarkdownPreview.vue`（渲染知识/日志 Markdown，前端白名单过滤脚本与危险属性）、`TagSelector.vue`、`EmptyState.vue`（统一空态：插画/图标 + 文案 + 主按钮）、`Pagination.vue`（封装 Element Plus 分页，沿用 page/size 约定）。
- `api/sse.ts`：基于 `fetch` + `ReadableStream` 的 SSE 解析工具（POST、带 Bearer、支持 AbortController 停止生成、解析 event/data 行）。
- 样式走查：核对卡片圆角、色板、状态胶囊、列表四态与 `layouts/MainLayout.vue` 细节（布局大改先与队长同步）。

### 4.2 页面交付

| 页面 | 路由 | 接口 | 要点 |
| --- | --- | --- | --- |
| 全局检索 | `/search?q=` | API-29 | 搜索框（支持 `-排除词`）、类型多选（全部/项目/知识/代码/Bug）、按类型分组展示命中条数与相关度、高亮关键词片段、顶部命中数与耗时、空结果提示并提供“新建知识”入口；筛选状态写入 URL |
| AI 助手 | `/ai` | API-32、33、34、43～46 | 左侧会话列表（分页、按最近消息倒序、重命名、删除二次确认）；右侧对话区（SSE 增量渲染、停止生成、引用来源编号与正文上标对应、点击按 route 跳转 `/knowledge/{id}` `/bugs/{id}` `/snippets/{id}` 或 `/projects`）；输入框 Enter 发送 / Shift+Enter 换行，生成中禁用；保存为知识：弹窗可编辑标题/分类/正文 → API-34；错误气泡含错误码与“重试”并保留原问题；未检索到资料时的“资料不足”提示；AI 未启用时输入框置灰提示 |
| 工作台 | `/dashboard` | API-35 | 四张统计卡片（进行中项目/待办任务/知识条目/已解决 Bug，点击带筛选跳对应列表）、最近活动（10 条，点击跳详情）、学习目标进度条、待办任务（按优先级，支持点击流转）、常用片段 Top3（点击复制）；新用户空状态引导“创建第一个项目” |
| 个人成长 | `/growth` | API-36、37、47、48、38 | 学习目标列表（进度条、截止日期、新建/编辑/放弃）、近 6 个月投入柱状图（不引入图表库，用 CSS 或内联 SVG 实现，悬停显示明细）、学习记录流水（新增：内容/日期/耗时/可关联目标；删除二次确认）、导出个人资料包按钮（下载 JSON，文件名含账号与时间） |

### 4.3 验收与测试

- 以上页面在登录态下走通；`npm run build` 通过；AI 页面在 Mock 模式下验证正常回答、无资料“资料不足”、错误重试三条路径（后端 Mock 由队长提供，含 `#mock-timeout` 触发 50301）。
- 不得用静态假数据冒充接口结果（接口未就绪时可显示骨架屏/空态，联调后必须走真实接口）。

## 5. 协作规则

- 分支：`main`（稳定交付）、`dev`（集成）、`feature/knowledge-assets`（B）、`feature/frontend-ai`（C）、`feature/core-*`（队长）。功能分支合入 `dev`，集成验证后由队长合入 `main`；每周至少一次联调演示。
- 提交信息：`feat|fix|docs|refactor|test(scope): 简述`，例：`feat(knowledge): 知识条目 CRUD 与标签关联`。
- 接口或数据库结构变更：先改 `docs/api.md`（字段/接口/错误码）→ 通知对方 → 再写代码；数据库保持 19 表不改表名/列名（如确需新增列先找队长评估并同步 database.md）。
- 不提交 `.env`、密钥、数据库密码；日志不得打印密码/token；不写跨用户数据；不改他人目录文件。
- 遇到阻塞先查 `docs/api.md` 与 `docs/database.md`，仍不明确找队长确认，不自行猜测改契约。
- 阶段汇报格式（交接包第 13 节）：目标完成情况（对应 FR/AC）→ 新增/修改文件清单 → 数据库变更 → API 变更 → 本地运行命令与环境变量 → 自动化/手工测试结果（通过/失败/未测）→ 已知问题与风险 → 下一步。

## 6. 可直接复制给队友的启动提示词

### 给队友 B

```text
你用 DevOS 仓库（D:\summer\JAVAcode\DevOs）的 dev 分支切出 feature/knowledge-assets，负责 M3 技术知识库、M4 代码资产库、M5 Bug 经验实验室的全栈开发（后端 module/knowledge、module/snippet、module/bug 与对应前端 views/knowledge、views/snippet、views/bug）。
先读：docs/team-assignment.md 第 2 节（现成基座）、第 3 节（你的任务书）、docs/api.md（接口契约与 DTO）、docs/database.md（表与字典）、DevOS-04-界面原型文档.docx 第 5、6 章。
约束：只改你目录内的文件；归属校验在 Service 层做（UserContext.requireUserId() + user_id 条件，查不到 40301）；保存/删除后调用 MemoryIndexService.upsert/delete；ID 字符串化、时间格式化沿用现有基座。
每完成一个模块先自测（mvn test + 接口冒烟 + npm run build），再按交接包第 13 节格式汇报，不要一次性把三个模块全写完才测。
```

### 给队友 C

```text
你用 DevOS 仓库（D:\summer\JAVAcode\DevOs）的 dev 分支切出 feature/frontend-ai，负责前端公共组件与 /search、/ai、/dashboard、/growth 四个页面（及 api/search.ts、api/ai.ts、api/dashboard.ts、api/goal.ts）。后端接口由队长提供，契约以 docs/api.md 为准。
先读：docs/team-assignment.md 第 2.2 节（现成基座与约定）、第 4 节（你的任务书）、docs/api.md（接口与 DTO）、DevOS-04-界面原型文档.docx 第 3、7、8、9 章。
约束：只改你目录内的文件；布局/路由/request.ts 大改先与队长同步；不得用静态假数据冒充真实接口；AI 流式用 fetch + ReadableStream 自行解析 SSE，支持停止生成；页面覆盖加载/有数据/空/出错四态。
先做不依赖后端的公共组件与搜索页，接口就绪后逐页联调，每个页面完成后 npm run build 并按交接包第 13 节格式汇报。
```

## 7. 队长决策记录与协作节奏（2026-12-24）

| 编号 | 事项 | 决定 |
| --- | --- | --- |
| D1 | 详情路由 | 由队长在 `router/index.ts` 统一补齐 `/knowledge/:id`（`knowledge-detail`）、`/snippets/:id`（`snippet-detail`）、`/bugs/:id`（`bug-detail`），并放置对应占位视图（`KnowledgeDetailView.vue` / `SnippetDetailView.vue` / `BugDetailView.vue`）；队友只替换自己的视图文件，不改路由。 |
| D2 | Markdown 渲染 | 队友 B 在 `views/knowledge/` 内自研「先整体 HTML 转义，再做受限 Markdown 渲染」组件（标题/粗体/斜体/行内代码/代码块/列表/引用/仅 http(s) 链接/段落换行），不引依赖、不改 `package.json` 与公共文件，禁止对原始文本直接 `v-html`；队友 C 的 `components/MarkdownPreview.vue`（props `source: string`）交付后由队长评估统一替换。 |
| D3 | API-21 一致性 | 知识↔项目关联双写 `knowledge_item.project_id`，规则见 `docs/api.md` 5.1；API-21 复用 M6 `MemoryLinkService.create(...)`；M2 项目概览 `knowledgeCount` 与 API-16 `projectId` 筛选以 `knowledge_item.project_id` 为准。 |
| D4 | 分类 count 口径 | `count` = 直接归属该分类且 `deleted=0` 的条目数（含草稿/已发布/归档），不含子分类。 |
| D5 | memory_link 语义 | 业务资源关联表（多态 src/dst），不用于 `memory_item` 之间关系；`schema.sql` 注释与 `docs/database.md` 第 6 节已定稿。 |
| D6 | DB_USER | 本地开发确认 `DB_USER=root`（环境变量未设置时默认 root）。 |
| D7 | 推送权限 | 仓库协作者已生效（`ljyouo652`、`m-mjj` 均为 write）。推不上去是本地认证问题：用 `gh auth login` 选 HTTPS，或把本机 SSH 公钥加到自己的 GitHub 账号后 `ssh -T git@github.com` 验证。分支：功能分支 → `dev` → 队长验证后合 `main`；推送前先 `git pull --rebase origin <你的分支>` 同步队长的新提交。 |
| D8 | 联调节奏 | 每个模块完成即自测并推分支；队长每周至少组织一次联调演示（三端合到 `dev` 跑通 AC），当前阶段先完成：B 的 M3/M4/M5 + C 的组件与四个页面。 |
| D9 | P7 环境 | 必须用 MySQL 8 + ngram（MariaDB 10.4 不支持 `WITH PARSER ngram`，`schema.sql` 无法实跑）；队友可用 `deploy/docker-compose.dev.yml` 起 MySQL 8（3307 端口，自动导入 schema.sql + seed.sql），说明见 `docs/setup.md`；AC-06 / API-28 的最终复测由队长在 MySQL 8 环境统一执行。 |
| D10 | 文档补记 | `docs/api.md` 5.1 需补记队友 B 阶段 1 的 8 项实现细节，待 B 提供清单后由队长补入。 |


## 8. 阶段三任务清单（2026-12-29 发布）

主题：**分支整合 → 联调验证 → 验收留证 → 交付收口**。两个功能分支均已推送并各自构建通过，但在 C 的四个页面文件上发生重叠（B 在做全站主题时改写过一遍，C 又独立实现了完整版本）。

### 8.1 分支审计（2026-12-29）

| 分支 | 顶端 | 内容 | 校验 |
| --- | --- | --- | --- |
| `feature/knowledge-assets`（队友 B，23 个提交） | `09311ec` | 后端 M3/M4/M5：`module/knowledge`（知识 CRUD、分类树、标签、内容关联 API-16～21、G-02/G-07，API-21 已复用 `MemoryLinkService`）、`module/snippet`（API-22～24、G-03）、`module/bug`（API-25～28、API-40～42、G-04/G-08，`BugSimilarMapper.xml`）；前端 `views/knowledge\|snippet\|bug` 列表与三个详情页、自研 `views/knowledge/MarkdownView.vue`；**全站 Aurora 玻璃主题**（`main.ts`、`App.vue`、`assets/styles/{variables,global,aurora}.css`、`motion/*` 6 个文件、`layouts/MainLayout.vue`、`components/AuthShell.vue`、`views/project` 样式微调）；**改写了 C 负责的 4 个页面**（ai/dashboard/growth/search，走自建 `api/aurora.ts`）；新增 `views/memory/MemoryGraphView.vue` 与 `router/index.ts` 的 `memory-graph` 路由 | `mvn test` 6/6 通过；`npm run build` 通过 |
| `feature/frontend-ai`（队友 C，4 个提交） | `c30d095` | `components/{MarkdownPreview,TagSelector,EmptyState,Pagination}.vue`、`api/{ai,dashboard,goal,search,sse,types}.ts`、`views/{search,ai,dashboard,growth}` 四页完整实现（含 SSE 流式、会话、四态与窄屏断点） | `npm run build` 通过 |
| `integration/stage3`（队长新建，整合基准） | `09311ec` | = `feature/knowledge-assets` 顶端，供 C 在其上解决冲突 | 已推送 |

`git merge-tree` 结论：两分支**只有 4 个冲突文件**——`frontend/src/views/ai/AiView.vue`、`frontend/src/views/dashboard/DashboardView.vue`、`frontend/src/views/growth/GrowthView.vue`、`frontend/src/views/search/SearchView.vue`；其余文件可自动合并（C 未改任何公共文件；B 的 `router/index.ts` 为纯追加）。

### 8.2 阶段三决策（D11～D16）

| 编号 | 事项 | 决定 |
| --- | --- | --- |
| D11 | 主题基线 | 全站视觉以队友 B 的 Aurora 主题为准：`main.ts`、`App.vue`、`assets/styles/*`、`motion/*`、`layouts/MainLayout.vue`、`components/AuthShell.vue` 采用 B 版本；`router/index.ts` 的 `memory-graph` 路由保留。 |
| D12 | 四个重叠页面归属 | 功能实现以**队友 C 的版本**为准（含 C 的 `api/{ai,dashboard,goal,search,sse,types}.ts` 与 `components/*`）；B 写的这 4 页只作视觉参考。由 C 在解决冲突时把自己的四页套上 B 的 Aurora 视觉（玻璃卡片、主题色、动效类名参照 `aurora.css` / `motion.css` 与 B 的其它页面）。 |
| D13 | `api/aurora.ts` 清理 | 整合完成后由队长删除 `frontend/src/api/aurora.ts`（dashboard/search/goal/ai 封装与 C 的 api 模块重复），删除前确认无残留引用。 |
| D14 | Markdown 统一 | 以 C 的 `components/MarkdownPreview.vue`（props `source: string`，先整体转义再白名单渲染）为唯一渲染组件；B 把 `views/knowledge/MarkdownView.vue` 的调用处替换为 `MarkdownPreview` 并删除自研 `MarkdownView.vue`。 |
| D15 | 公共文件纪律重申 | 本阶段起公共文件（`router/index.ts`、`main.ts`、`App.vue`、`assets/styles/*`、`layouts/*`、`docs/*`、`database/schema.sql`、`package.json`）只由队长修改；B 本轮的主题改动经队长评审后一次性并入，后续不再重复提交公共文件。 |
| D16 | 记忆图谱 | `/memory-graph`（`views/memory/MemoryGraphView.vue`，数据来自项目/知识/代码/Bug 真实列表 API）作为增强页保留，纳入 AC-06 回归范围，不替代全局搜索页。 |

### 8.3 任务清单

| 编号 | 负责人 | 任务 | 交付物 | 截止 | 验收口径 |
| --- | --- | --- | --- | --- | --- |
| T3-1 | 队长 | 建整合基准 `integration/stage3`（= B 分支 `09311ec`）并推送 | 远端分支已存在 | 12-29 | 已完成 |
| T3-2 | 队友 C | 把 `integration/stage3` 合进 `feature/frontend-ai`，解决 4 个视图冲突：保留自己的功能逻辑与 api 调用，套用 B 的 Aurora 视觉；`npm run build` 通过后推送 | `feature/frontend-ai` 新提交 | 12-31 | 冲突全解、构建通过、四页在 Aurora 主题下功能不回退 |
| T3-3 | 队友 B | ① 补发阶段 1「8 项实现细节清单」（API-16～28、40～42、G-02～G-04、G-07、G-08 的入参校验、返回口径、状态流转、错误码、排序分页默认值、索引写入时机、关联与 `project_id` 处理、用到的表字段），供队长补进 `docs/api.md` 5.1；② 按 D14 用 `components/MarkdownPreview.vue` 替换自研 `MarkdownView.vue` 并删除旧文件；③ 提供 M3/M4/M5 接口冒烟用例表（每条接口：正常、跨用户 40301、不存在、参数错、状态/权限异常） | 清单文本 + `feature/knowledge-assets` 新提交 | 12-31 | 清单可直接转成冒烟脚本；构建通过 |
| T3-4 | 队长 | 在 `dev` 合入两分支：后端 M3～M5 接口冒烟（API-16～28、40～42、G-02～G-04、G-07、G-08）、回归 `smoke_m2_m8.py` 109 项与 `smoke_link_sync.py` 13 项、`mvn test`、`npm run build`；删除 `api/aurora.ts`；核对 B 对 `views/project` 的样式微调 | `dev` 合并提交 + 冒烟结果 | 01-02 | 全绿后合 `main` |
| T3-5 | 队长 | 文档收口：`docs/api.md` 5.1 补记 T3-3 清单；`docs/plan.md`、`docs/team-assignment.md`、`README.md`、`docs/setup.md` 同步 Aurora 主题、`/memory-graph` 路由与最新进展 | docs 提交 | 01-02 | 文档与代码一致 |
| T3-6 | 队长 | P7 部署：补后端 Dockerfile、前端 Nginx Dockerfile 与全栈 `deploy/docker-compose.yml`（mysql8 + backend + frontend，含环境变量与健康检查），README 一键启动 | `deploy/*` | 01-04 | `docker compose config` 通过；条件允许时实跑 |
| T3-7 | 队长 | MySQL 8 + ngram 环境复测 AC-06 / API-28（中文检索、单字降级、草稿隔离、归档可见）并留证 | `docs/acceptance.md` | 01-04 | 复测记录齐全 |
| T3-8 | 全员 | 浏览器实机验收与 AC 留证：按 AC-01～AC-09 每项记录环境、测试账号、步骤、预期、实际、截图或接口证据；B 负责 AC-03/AC-04/AC-05 与 AC-06 的知识检索条目，C 负责 AC-07/AC-08 的页面条目，队长负责 AC-01/AC-02/AC-06/AC-09 与汇总 | 各自验收记录文本 | 01-04 | 汇总进 `docs/acceptance.md`，有失败项则登记缺陷编号并修复复验 |

### 8.4 整合流程（Git）

1. 队长已推送 `integration/stage3`（= `09311ec`）。
2. 队友 C：`git fetch origin && git checkout feature/frontend-ai && git merge origin/integration/stage3`；冲突只在 4 个视图文件，按 D12 解决；`cd frontend && npm run build` 通过后 `git push origin feature/frontend-ai`。若需要把 B 的样式类合进自己的模板，以不改自己的数据流/接口调用为底线。
3. 队友 B：在 `feature/knowledge-assets` 上完成 T3-3（D14 替换 + 清单）后 `git push origin feature/knowledge-assets`，不要动 C 的 4 个视图与公共文件。
4. 队长：在 `dev` 上合入两分支，按 T3-4 验证、T3-5 文档、再合 `main`。
5. 合并后的公共文件只由队长改（D15）。

### 8.5 风险与注意事项

- B 的 Aurora 主题在 `main.ts` 里强制 `document.documentElement.classList.add('dark')` 并引入了 `element-plus/theme-chalk/dark/css-vars.css`，C 的页面若硬编码浅色值需改为走 `variables.css` 语义变量，否则在深色玻璃背景下会出现对比度问题。
- `api/aurora.ts` 未删除前会与 C 的 api 模块并存，注意不要出现同名 `SearchResultVO`/`DashboardVO` 类型冲突（以 C 的 `api/types.ts` 为准）。
- `views/memory/MemoryGraphView.vue` 由 B 维护，但路由在公共文件，后续若改路径由队长处理。
- 后端 M3～M5 尚未经队长冒烟，合并前以 T3-4 结果为准；若发现与 `docs/api.md` 契约不符，以文档为准由 B 修。

### 8.6 队长侧进展（2026-12-29 下午）

| 任务 | 状态 | 说明 |
| --- | --- | --- |
| T3-1 整合基准 | 完成 | `integration/stage3` = `09311ec` 已推送 |
| T3-4 后端合并与冒烟 | 后端部分完成 | 已在 dev 合并 `feature/knowledge-assets`（合并提交 `2590e10`）；新增 `smoke_m3_m5.py` 157/157 通过，回归 `smoke_m2_m8.py` 109/109、`smoke_link_sync.py` 13/13，`mvn test` 6/6，前端 `npm run build` 通过。**待 C 合并 `feature/frontend-ai` 后**做前端四页联调、删除 `api/aurora.ts` 并合 `main` |
| T3-5 文档收口 | 部分完成 | `docs/acceptance.md` 已建；`docs/plan.md`、`docs/setup.md` 3.3、`deploy/README.md`、根 `README.md` 已同步；`docs/api.md` 5.1 补记待 B 的清单 |
| T3-6 全栈 deploy | 配置完成（未实机 up） | `backend/Dockerfile`、`frontend/Dockerfile`、`frontend/nginx/default.conf`、`deploy/docker-compose.yml`、`deploy/.env.example`、`.gitattributes`；`docker compose config` 通过（daemon 未运行） |
| T3-7 AC-06/API-28 复测 | 完成 | 本机 MySQL 8.0.44（`ngram_token_size=2` + `WITH PARSER ngram`）下中文检索/草稿隔离/归档可见/单字降级/API-28 相似推荐均通过，记录见 `docs/acceptance.md` §2.6 |
| T3-8 AC 验收留证 | 接口级完成 | `docs/acceptance.md` 已列 AC-01～AC-09 接口级证据与页面级待补清单（B：AC-03/04/05 与 AC-06 知识条目；C：AC-07/08；队长：AC-01/02/06/09） |

## 9. 最终冲刺任务书（2026-12-29 一次性发布，覆盖 P7 剩余与交付收口）

本节为剩余全部工作的总任务书，自发布起替代零散口头派工；范围覆盖阶段三剩余项与 P7 交付收口。三人分工、验收口径与合并规则以此节为准。

### 9.1 里程碑与时间

| 里程碑 | 截止 | 完成标志 | 主责 |
| --- | --- | --- | --- |
| M1 冲突解决 | 2026-12-31 | `feature/frontend-ai` 含 Aurora 视觉、功能不回退、`npm run build` 通过并推送 | 队友 C |
| M2 代码冻结 | 2026-01-02 | B/C 只修缺陷不再新增功能；两分支合入 `dev`，后端冒烟与前端构建全绿 | 队长 + 全员 |
| M3 验收留证 | 2026-01-04 | AC-01～AC-09 每项都有证据，`docs/acceptance.md` 汇总定稿 | 全员 + 队长 |
| M4 交付收口 | 2026-01-05 | README / 部署文档 / 演示动线 / 答辩 PPT 大纲齐备，`main` 前移并打 tag | 队长 |

> 需求文档 V1.1、设计文档 V1.0、数据库文档 V1.0 与界面原型 V1.0 为冻结基线；阶段四不再改需求口径，仅允许补充说明。

### 9.2 队友 B 最终任务书（M3/M4/M5）

| 编号 | 任务 | 交付物 | 截止 | 验收 |
| --- | --- | --- | --- | --- |
| B-1 | 补发阶段 1「8 项实现细节清单」：入参校验 / 返回口径 / 状态流转 / 错误码 / 排序分页默认值 / 索引写入时机 / 关联与 `project_id` 处理 / 使用到的表字段 | 清单文本（发队长） | 12-31 | 队长已按实测写入 `docs/api.md` 5.2，你只需标出差异项并给修正建议 |
| B-2 | 按 D14 用 `components/MarkdownPreview.vue`（props `source: string`）替换 `views/knowledge/MarkdownView.vue` 的调用，并删除自研 `MarkdownView.vue` | `feature/knowledge-assets` 提交 | 12-31 | 知识详情页渲染正常、构建通过、仓库内无重复渲染组件 |
| B-3 | 清理前端重复件：确认 `api/aurora.ts` 不再被你的文件引用（仍被引用则改用 C 的 `api/{ai,dashboard,goal,search,sse,types}.ts`） | 提交或说明 | 12-31 | 合并后 `api/aurora.ts` 可由队长直接删除 |
| B-4 | 页面级验收证据：AC-03 技术知识库、AC-04 代码资产库、AC-05 Bug 经验实验室、AC-06 知识检索条目；每项按「环境 / 测试账号 / 步骤 / 预期 / 实际 / 截图或接口证据」记录，截图文件名用 ASCII | 验收记录文本 + 截图 | 01-04 | 汇总进 `docs/acceptance.md` §2.3～§2.6 |
| B-5 | 索引一致性自查：知识 / 代码 / Bug 的新建、修改、删除、提交方案是否都同步 `memory_item` 索引，逐一核对后回复确认清单 | 自查结论 | 01-02 | 与队长 157 项冒烟结果一致，无遗漏 |
| B-6 | 缺陷值守：合并后 48 小时内响应队长派发的缺陷单，只改自己的目录（`module/{knowledge,snippet,bug}`、`views/{knowledge,snippet,bug}`），公共文件与他人目录的问题一律报队长 | 修复提交 | 持续 | 缺陷闭环登记 |
| B-7 | 交付前自查：无调试代码、无 `console.log` 残留、无硬编码口令或 token、提交信息用 `feat|fix|docs|refactor|test(scope): ...` 前缀 | 自查结论 | 01-04 | 评审无异议 |
| B-8 | 最终自测报告（按交接包第 13 节格式）：文件清单、接口变化、运行方式、测试结果、已知问题与风险 | 报告文本 | 01-04 | 格式齐全、结论可核对 |

### 9.3 队友 C 最终任务书（前端组件与四页）

| 编号 | 任务 | 交付物 | 截止 | 验收 |
| --- | --- | --- | --- | --- |
| C-1 | 解 4 个视图冲突（`views/ai/AiView.vue`、`views/dashboard/DashboardView.vue`、`views/growth/GrowthView.vue`、`views/search/SearchView.vue`）：功能逻辑取你的版本，套用 B 的 Aurora 视觉类名与结构；不要引入 `api/aurora.ts` | `feature/frontend-ai` 提交 | 12-31 | 冲突全解、`npm run build` 通过、四页功能不回退 |
| C-2 | 统一 API 层：只保留自己的 `api/{ai,dashboard,goal,search,sse,types}.ts`；确认与 B 新增的 `api/{knowledge,snippet,bug}.ts` 无同名类型冲突 | 提交或说明 | 12-31 | 合并后可直接删除 `api/aurora.ts` |
| C-3 | 公共组件四件套（`MarkdownPreview` / `TagSelector` / `EmptyState` / `Pagination`）对 B 页面的可用性确认：B 的知识详情页将改用你的 `MarkdownPreview`，props 保持 `source: string` 不变 | 确认回复 | 01-02 | B 替换后渲染正常 |
| C-4 | 页面级验收证据：AC-07 AI 助手、AC-08 工作台 / 成长 / 导出，格式同 B-4 | 验收记录文本 + 截图 | 01-04 | 汇总进 `docs/acceptance.md` §2.7～§2.8 |
| C-5 | 四态与响应式自查：四页在 1280 / 1024 / 768 宽度下不破版，且都具备加载 / 有数据 / 空 / 出错四态 | 自查结论 + 截图 | 01-04 | 评审通过 |
| C-6 | AI 页流式自查：流式输出、停止生成、会话认领、引用来源可点跳转、保存为知识需选分类 | 自查结论 | 01-04 | 与 API-32/33/34 行为一致 |
| C-7 | 缺陷值守：合并后 48 小时内响应，只改 `components/`、`views/{search,ai,dashboard,growth}`、`api/` | 修复提交 | 持续 | 缺陷闭环登记 |
| C-8 | 最终自测报告（按交接包第 13 节格式） | 报告文本 | 01-04 | 格式齐全、结论可核对 |

### 9.4 队长最终任务书（P7 收口）

| 编号 | 任务 | 交付物 | 截止 | 验收 |
| --- | --- | --- | --- | --- |
| K-1 | 合并 `feature/frontend-ai` 到 `dev`，复核冲突解决结果；跑 `smoke_m3_m5.py` 157 项、`smoke_m2_m8.py` 109 项、`smoke_link_sync.py` 13 项、`mvn test`、`npm run build` | 合并提交 + 冒烟结果 | 01-02 | 全绿 |
| K-2 | 删除 `frontend/src/api/aurora.ts`；评审 B 对 `views/project` 的样式微调是否保留；复核 Aurora 主题在深色玻璃背景下的对比度 | 清理提交 | 01-02 | 无残留引用、构建通过 |
| K-3 | 文档定稿：`docs/api.md`（5.1 / 5.2）、`docs/acceptance.md` 汇总、`README.md`、`docs/setup.md`、`docs/plan.md`、`docs/team-assignment.md`、`deploy/README.md` 同步到最终状态 | docs 提交 | 01-04 | 文档与代码一致、无过期描述 |
| K-4 | Docker 全栈实跑：启动 Docker Desktop 后 `docker compose -f deploy/docker-compose.yml up -d --build`，验证容器健康检查、前端 Nginx 代理 `/api` 与 SSE 流式；若环境仍不可用，README 明确标注「配置已校验、未实机跑」并以本地运行方案作为验收依据 | 验证记录 | 01-04 | 有实跑日志或明确降级说明 |
| K-5 | 最终版 MySQL 8 + ngram 回归复测（AC-06 / API-28）在合并后的代码上再跑一次 | 复测记录 | 01-02 | 与 `docs/acceptance.md` §2.6 一致 |
| K-6 | 演示动线整理：建项目 → 写知识 → 关联代码片段 → 登记 Bug 并提交方案 → 全局搜索 → AI 问答引用 → 确认保存为知识 → 工作台统计 → 成长记录 → 导出 JSON；写 1 分钟开场 + 3 分钟动线 + 2 分钟总结的演示脚本 | 演示脚本 | 01-04 | 脚本可照读、每步有对应账号与页面 |
| K-7 | 验收汇总与缺陷闭环：`docs/acceptance.md` 定稿，未通过项登记缺陷编号与修复状态 | 验收文档 | 01-04 | 每项 AC 有结论 |
| K-8 | `main` 前移并打 tag `v0.1.0`，在 `docs/plan.md` 写 release note（变更清单、已知问题、部署方式） | tag + release note | 01-05 | `main` 为最终可交付状态 |
| K-9 | 答辩材料：PPT 大纲（需求 / 设计 / 实现 / 演示 / 总结）与讲稿要点 | PPT 大纲 | 01-05 | 与实际功能一致，可直接展开 |

### 9.5 交付物清单（交付当天必须齐备）

| 类别 | 内容 |
| --- | --- |
| 代码 | `main` 分支 + tag `v0.1.0`；前后端可构建可运行；`deploy/` 一键启动（配置已校验） |
| 文档 | `README.md`、`docs/{architecture,database,api,plan,setup,team-assignment,acceptance}.md`、`database/{schema,seed}.sql` |
| 演示 | 演示账号（`admin` / `demo`）、演示数据、演示动线脚本、答辩 PPT 大纲与讲稿 |
| 验收 | AC-01～AC-09 的证据与结论、缺陷清单闭环情况 |

### 9.6 缺陷响应与合并规则

- 缺陷单格式：`[模块][严重度] 现象 - 复现步骤 - 期望 - 实际 - 证据`；严重度分阻断 / 严重 / 一般 / 建议。
- 归属：按目录归属，谁的目录谁改；公共文件（`router/index.ts`、`main.ts`、`App.vue`、`assets/styles/*`、`layouts/*`、`docs/*`、`database/schema.sql`、`package.json`）与跨模块改动一律由队长改。
- 合并：功能分支 → `dev`（队长验证）→ `main`（队长统一前移）；推送前先 `git pull --rebase origin <分支>`；禁止多人直接改同一公共文件。
- 冲突原则：功能归页面归属人，视觉归主题提供人（D12）；19 张表与列名、错误码与统一响应结构不得擅改。
- 冻结：2026-01-02 起不再新增功能点，只接受缺陷修复与文档补充。

### 9.7 通用协作规范

- 每日同步阻塞给队长，由队长记入本文件 §8.6；每周至少一次联调演示。
- 提交信息前缀：`feat|fix|docs|refactor|test(scope): ...`；一个提交只做一件事。
- 新建目录与文件名一律 ASCII（英文 / 拼音 / 数字 / 连字符 / 下划线），正文与注释可中文。
- 不提交 `.env`、密钥、口令、`node_modules`、`target`、`dist`；密钥只从环境变量读取。
- 后端接口或数据结构变更必须同步 `docs/api.md` 与 `docs/database.md`；状态机与错误码变更先与队长确认。
- 每次交付按《交接包》第 13 节格式汇报（目标与完成情况、文件清单、数据库变更、API 变更、运行方式、测试结果、已知问题、下一步）。

### 9.8 风险与兜底方案

| 风险 | 兜底 |
| --- | --- |
| C 未在 12-31 前解完冲突 | 队长代解（保留 C 的数据流与 API 调用，套 Aurora 类名），C 于 01-02 前复核；必要时以 B 版视觉为底稿、C 版逻辑回填 |
| B 的 T3-3 清单或 MarkdownPreview 替换未完成 | 队长按 157 项冒烟实测口径补记（`docs/api.md` 5.2 已完成），Markdown 由队长统一替换，范围仅限 `views/knowledge` |
| Docker daemon 不可用 | 验收以本地 Maven / Vite 运行 + 冒烟脚本为准，`deploy/` 交付配置并在 README 标注未实跑 |
| 无真实模型 Key | 保持 `AI_PROVIDER=mock`，演示中明确「Mock 模式 + `#mock-timeout` 可现场演示降级」 |
| 中文检索单字不支持 | 演示与文档统一用 ≥2 字词，单字仅作降级说明 |
| 队长时间被答辩占用 | K-1 由 B 协助复跑后端冒烟，K-4 由 C 协助前端构建验证 |

### 9.9 任务完成状态（2026-12-31 收口）

| 编号 | 状态 | 结论与证据 |
| --- | --- | --- |
| B-1 | 已完成 | 8 项实现细节清单见 `handoff/team-b/T3-3/api-5.1-implementation-details.md`；实读核对出的 3 处差异（API-24 不刷新索引、API-26 status 可取 0～3、G-07 递归删子分类）已由队长写入 `docs/api.md` 5.2，另补 API-28 评分公式 |
| B-2 | 已完成 | 提交 `31ae989`：知识详情改用 `components/MarkdownPreview.vue`（props `source: string`），自研 `MarkdownView.vue` 已删除；合并后校验：仓库内 `MarkdownView` 零引用 |
| B-3 | 已完成 | 合并后由队长删除 `frontend/src/api/aurora.ts`（D13/K-2），删除前全量 grep 零引用 |
| B-4 | 已完成 | `handoff/team-b/T3-3/ac-evidence-ac03-ac04-ac05-ac06.md` + 11 张 ASCII 命名截图；已汇总进 `docs/acceptance.md` §2.10 |
| B-5 | 已完成 | `handoff/team-b/T3-3/index-sync-audit.md`：13 个写入入口索引一致性核对通过 |
| B-6 | 已完成 | `handoff/team-b/merge-risk-report.md` 上报 3 处合并风险；队长 K-1 合并时按建议取 B 版本处理（D14 知识详情、D16 记忆图谱）并删 `api/aurora.ts` |
| B-7 | 已完成 | 无调试代码、无 console 残留、无硬编码口令或 token |
| B-8 | 已完成 | `handoff/team-b/final-self-test-report.md`（第 13 节格式） |
| C-1 | 已完成 | `a293da8` 合并 `integration/stage3` 并按 D12 保留自身功能、叠加 Aurora 视觉；合并时唯一冲突 `components/MarkdownPreview.vue` 取 C 版本（C 版已适配深色玻璃主题变量） |
| C-2 | 已完成 | C 分支 `api/aurora.ts` 零引用，合并后由队长删除 |
| C-3 | 已完成 | B 的知识详情已改用 C 的 `MarkdownPreview`，props 签名未变，双方一致 |
| C-4 | 未交付 | 未提交页面级截图与自测报告；队长已补接口级证据与页面可达性证据（`docs/acceptance.md` §2.10），页面截图待 C 补交 |
| C-5 / C-6 | 未提供材料 | 四态与响应式、AI 流式自查结论未提交；队长侧已验证 9 条前端路由 200 与 SSE 首事件 0.136s |
| C-7 | 已开启 | 合并后 48 小时缺陷值守窗口开启，缺陷单发队长 |
| C-8 | 未交付 | 最终自测报告待补 |
| K-1 | 已完成 | 合并 `4a39b83`（B）与 `4222135`（C）；`mvn test` 6/6、冒烟 109 + 13 + 157 全绿、`npm run build` 通过 |
| K-2 | 已完成 | 删除 `api/aurora.ts`；D14/D16 校验通过（`MarkdownPreview` 引用正确、`MemoryGraphView` 含 `animateTransform` ×5、`memory-graph` 路由在位） |
| K-3 | 已完成 | `docs/api.md` 5.2 按实读核对修正 3 处；`docs/acceptance.md` 新增 §2.10；`README.md`、`docs/setup.md`、`docs/plan.md`、本文件同步 |
| K-4 | 已完成 | Docker 全栈实跑：mysql / backend / frontend 三容器 `healthy`，`/api/health` 经 Nginx 返回 UP，9 条前端路由 200，SSE 首事件 0.136s |
| K-5 | 已完成 | 合并后在 MySQL 8.0.44（`ngram_token_size=2` + `WITH PARSER ngram`）重跑 109 + 13 + 157 全绿 |
| K-6 | 已完成 | `docs/demo-script.md`（开场 + 主线动线 + 检查表 + 问答备用点） |
| K-7 | 已完成 | `docs/acceptance.md` 定稿；遗留项：AC-01/AC-02 与 AC-07/AC-08 页面截图待补 |
| K-8 | 已完成 | `main` 前移并打 tag `v0.1.0`，发布说明见 `docs/release-notes-v0.1.0.md` |
| K-9 | 已完成 | `docs/presentation-outline.md`（20 页 PPT 大纲 + 讲稿要点） |

**收口后遗留（不影响交付，需在答辩前补齐）**

1. AC-01/AC-02 页面截图（队长）。
2. AC-07/AC-08 页面截图与 C-8 最终自测报告（队友 C）。
3. 答辩 PPT 正文与讲稿终稿（队长，骨架已在 `docs/presentation-outline.md`）。
