# 分阶段实施计划

原则：按阶段实施，每阶段先说明目标、涉及文件、数据库变化、接口变化与验证方式，编码→跑测试→修复→汇报，再进入下一阶段。不一次性生成整个系统。

## 1. 阶段总览

| 阶段 | 范围 | 里程碑产物 | 验收对应 |
| --- | --- | --- | --- |
| P0 方案与仓库（已完成） | 文档基线、ER/表结构、`schema.sql`、API 草案、方案文档 | Git 仓库 + 19 表已建 + docs | — |
| P1 基础与认证（已完成 2026-12-24） | M1 账户与认证 + 前后端工程骨架 | 可启动前后端；注册/登录/资料/改密/偏好；`/api/health`；双账号隔离基座；`MemoryIndexService` 索引写入接口 | AC-01、AC-09（部分） |
| P2 项目管理 | M2 项目、任务、开发日志 | 项目 CRUD/归档/软删、概览计数、任务状态机、日志 | AC-02 |
| P3 知识资产 | M3 知识库、M4 代码资产、M5 Bug 实验室（含 M6 索引写入） | 三类资料 CRUD/关联/标签/分类、Bug 解决方案与转知识、保存后写 memory_item | AC-03、AC-04、AC-05 |
| P4 记忆引擎 | M6 统一索引维护、关联、全局搜索 | `/api/search` 分组检索 + 高亮、关联维护、索引重建命令 | AC-06 |
| P5 AI 助手 | M7 会话、问答（SSE）、总结、保存 | `AiService` + `MockAiService`、会话管理、引用来源、确认后保存 | AC-07 |
| P6 工作台与成长 | M8 工作台、学习目标/记录、导出 + 管理统计 | `/api/dashboard`、`/api/goals`、`/api/learning-records`、`/api/export`、`/api/admin/stats` | AC-08 |
| P7 集成与交付 | 端到端联调、双账号越权测试、异常/降级测试、部署文件、演示数据、README | 验收记录（AC-01～AC-09）、docker compose/nginx、可复现启动说明 | 全部 |

## 2. 各阶段详情

### P0 方案与仓库（已完成）

- 目标：读文档、建仓库、出 ER/表结构、SQL 与 API 草案。
- 产物：`database/schema.sql`（已在 MySQL 8.0.44 实跑，19 表 + ngram 全文索引通过）、`database/seed.sql`（占位）、`docs/{architecture,database,api,plan,setup}.md`、`.env.example`、`.gitignore`、`README.md`。
- 验证：`SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='devos'` = 19。

### P1 基础与认证（M1）（已完成）

- 目标：后端可启动并连上 `devos` 库；实现注册、登录、登出、个人资料查询/修改、修改密码、偏好设置、`/api/health`；前端可登录进入后台布局壳。
- 涉及文件（计划）：`backend/pom.xml`、`application.yml`、`common/*`、`config/*`、`security/*`、`module/account/**`、`resources/mapper/*`；`frontend/` 初始化（`package.json`、`vite.config.ts`、`router`、`stores/user.ts`、`api/request.ts`、`views/account/LoginView.vue`、`RegisterView.vue`、`layouts/*`）。
- 数据库：无结构变化；`user`、`user_setting` 开始写入。
- 接口：API-01～06 + 补充 G-09（偏好，待确认）+ G-01（health，待确认）。
- 验证：Maven 单元测试（JwtUtil、密码校验、注册重名校验）；curl 冒烟：注册→登录→带 token 调 profile→无 token 401→改密后旧密码失效；前端 `npm run build` 通过并浏览器实拍登录页。

### P2 项目管理（M2）

- 目标：项目列表/创建/编辑/归档/软删、项目概览（知识/代码/Bug/未完成任务计数 + 最近活动）、任务增改删与状态流转、开发日志增改删（待确认 Q3）。
- 数据库：`project`、`project_task`、`project_event`、`memory_item`（项目索引）。
- 接口：API-07～15 + 补充 G-05/G-06。
- 验证：状态机非法流转 40901；乐观锁冲突 40901；第二账号访问 A 的项目返回 40301；概览计数与库中数据一致。

### P3 知识资产（M3 + M4 + M5）

- 目标：知识条目 CRUD、分类树、标签、项目关联（knowledge_relation→memory_link）；代码片段 CRUD、复制计数、按语言/标签筛选；Bug 登记/详情/原因方案/相似问题/转知识草稿；保存后写入 `memory_item`。
- 数据库：`knowledge_item`、`knowledge_category`、`tag`、`knowledge_tag`、`code_snippet`、`snippet_tag`、`bug_record`、`bug_solution`、`memory_item`、`memory_link`。
- 接口：API-16～28、API-40、API-41、API-42 + 补充 G-02/G-03/G-04/G-07/G-11/G-12/G-13。
- 验证：知识标题 > 120 拒绝、空正文拒绝；代码 > 20 万字符拒绝；标签删除后正文保留；Bug→知识草稿 source_type=3；跨用户关联返回 40301。

### P4 记忆引擎与全局搜索（M6）

- 目标：全局搜索按类型分组、加权排序（标题 3/标签 2/正文 1）、高亮片段；关联列表与解除；索引重建（管理命令/接口，待确认 G-10）；索引失败补偿。
- 接口：API-29～31、API-30/31 + 补充 G-08/G-10。
- 验证：四类资料各建一条，同关键词命中类型与排序正确；删除一条后搜索消失；第二账号搜索不到 A 的数据；清空 `memory_item` 后重建，条目数与业务表一致。

### P5 AI 助手（M7）

- 目标：`AiService` 接口 + `MockAiService`（默认，`AI_PROVIDER=mock`）；API-32 SSE 流式问答（首问自动建会话并返回 conversationId）；会话列表/详情/重命名/删除；API-33 总结；API-34 保存为知识草稿（source_type=2）；资料不足直接返回、不调用模型；限流 20 次/分钟。
- 接口：API-32、33、34、43～46。
- 验证：提问命中已保存资料且 references 含 sourceType/sourceId/title/route；无资料返回“资料不足”；Mock 可模拟 50301 与 42901；另一账号访问会话返回 40301；未确认不落 `knowledge_item`。

### P6 工作台与成长（M8）

- 目标：`/api/dashboard` 一次聚合（进行中项目、待办任务、知识条目、已解决 Bug、最近活动、目标进度、常用片段）；学习目标查询/新增更新；学习记录新增/删除（goalId 校验归属、累加/回算 progress）；JSON 导出（不含 password_hash，文件名含账号与时间）；`/api/admin/stats`。
- 接口：API-35～38、API-47、API-48、API-39。
- 验证：统计与真实数据一致；第二账号导出内容不含 A 的数据；导出的 JSON 不含敏感字段；删除学习记录后累计时长减少。

### P7 集成测试与交付

- 目标：按 AC-01～AC-09 执行验收并留证（接口响应/截图）；补 `deploy/`（Docker Compose + Nginx）与 `docs/setup.md` 最终启动命令；`seed.sql` 演示数据；README 收口。
- 验证：双账号交叉访问矩阵；AI 正常/无资料/不可用三态；`mvn clean package` + `npm run build` 成功；按文档从零启动冒烟。

## 3. 待确认事项（2026-12-24 已确认：Q1～Q10 均按“建议默认”执行）

| 编号 | 事项 | 文档冲突 / 风险 | 建议默认 |
| --- | --- | --- | --- |
| Q1 | `uk_project_user_name(user_id, name, deleted)` 在 `deleted` 为 TINYINT 时，同一用户第二次软删同名项目会唯一键冲突 | 设计文档索引与软删策略冲突 | 软删时把 `name` 改写为 `原名#del#{id}` 再置 `deleted=1`，不删索引不改表 |
| Q2 | 需求有但 48 条接口未覆盖的补充接口（见 api.md 附录 A） | 接口清单缺口 | 同意按附录 A 补充并回写 api.md |
| Q3 | FR-2.4 要求开发日志可编辑删除；DB 文档写“日志为追加写，不提供修改接口” | 需求 vs 数据库文档冲突 | 以需求为准，支持编辑/删除；删除为软删或追加撤销记录由你定 |
| Q4 | `learning_goal` 没有完成时间字段，需求表 5-1 说“完成时写入完成时间” | 字段缺失 | 用 `status=1` + `updated_at` 近似，不新增列（保持 19 表列不变） |
| Q5 | FR-4.2 提“片段可设置分类”，DB 无分类字段；“未收录语言归入 Other”，枚举里只有 `text` | 字段/枚举缺口 | 不新增分类字段（分类用语言+标签替代）；枚举保留文档原值 |
| Q6 | `user_setting` 偏好设置无对应接口（FR-1.2 提到界面偏好） | 接口清单缺口 | 新增 GET/PUT `/api/user/settings`（G-09） |
| Q7 | 知识标题长度：需求 FR-3.1 写 ≤120 字，DB `title` 为 VARCHAR(200) | 校验口径 | 应用层按 120 校验（DB 长度仅作上限） |
| Q8 | 管理员账号来源（API-39 需要 ADMIN；本期不提供自助提权） | 流程空白 | M1 完成后由 `seed.sql` 写入 1 个管理员 + 2 个演示账号 |
| Q9 | 头像上传无对应接口，仅 `avatar_url` 字段 | 接口缺口 | P1 先支持填写 URL；如需上传再加 `POST /api/files/avatar`（暂不做） |
| Q10 | Mock 模式如何覆盖 AC-07 的“无资料/不可用”两种场景 | 验证方式 | `MockAiService` 内置：检索 0 条→“资料不足”；问题含 `#mock-timeout`→50301；便于测试降级 |

## 4. 已知风险

- MySQL 全文检索中文依赖 ngram（已确认 `ngram_token_size=2`）；单字检索不支持，需在前端提示至少输入 2 个字符。
- 软删除与唯一索引、外键 `ON DELETE SET NULL` 的组合需在实现时以 Service 层逻辑为主（项目/分类删除的“置空”在实际业务中通过软删或显式 UPDATE 实现）。
- 本机无真实模型 Key，M7 仅 Mock 验证；真实模型接入留到后续（`AI_PROVIDER=openai-compatible`）。
- Maven 未进 PATH，执行前需临时加入。

## 5. 进展记录

- 2026-12-24：P1 完成。后端骨架（Spring Boot 3.3.5 / Java 21 / MyBatis-Plus 3.5.9 / Spring Security + JWT）与 M1 接口（API-01～06、G-01、G-09）落地；`mvn test` 6/6 通过，`mvn package` 成功，接口冒烟 32/32 通过；`MemoryIndexService.upsert/delete` 就绪供 M3/M4/M5 调用；前端骨架（登录/注册/布局/设置页 + 8 个占位页）已建。分工见 `docs/team-assignment.md`。
- 2026-12-24（凌晨）：队长负责的 P2～P6 部分完成。后端 M2 项目管理（API-07～15、G-05、G-06）、M6 检索与内容关联（API-29～31、G-10、G-11）、M7 AI 助手 Mock（API-32～34、API-43～46）、M8 工作台/成长/导出/管理统计（API-35～39、API-47、API-48）落地；`mvn test` 6/6 通过，`mvn package` 成功；M2/M6/M7/M8 冒烟 109/109 通过（覆盖跨用户 40301、检索分组/高亮/草稿与归档可见性、SSE 正常/资料不足/50301、索引重建、导出字段与敏感字段排除、管理员权限）。前端 `views/project` 列表/详情/弹窗页面完成，`npm run build` 通过。`database/seed.sql` 补齐（admin/demo 账号 + demo 演示数据，已实跑并重建索引）。修复：AI 上下文检索对自然语言问句增加字二元组降级召回（`topHits`）；未匹配路由由 50001 改为 40401。
- 待办（队友）：队友 B 完成 M3～M5（API-16～28、API-40～42、G-02～G-04、G-07、G-08 与 `views/knowledge|snippet|bug`）；队友 C 完成 `components/` 与 `views/search|ai|dashboard|growth`。
- 2026-12-24（上午）：队长完成协作统筹与文档定稿。补齐前端详情路由（knowledge/:id、snippets/:id、bugs/:id）与占位详情视图；M6 MemoryLinkService 增加「知识↔项目」关联双写 knowledge_item.project_id 与解除关联清理；memory_link 语义定稿并修正 schema.sql 注释与架构/数据库文档矛盾；docs/database.md 第 6 节 5 条待确认改为已确认；docs/api.md 5.1 补充详情路由、关联双写、分类 count 口径与 Markdown 渲染约定；新增 deploy/docker-compose.dev.yml（MySQL 8 开发环境，供队友在 MariaDB 不兼容 ngram 时使用）；docs/team-assignment.md 新增第 7 节队长决策记录（D1～D10）。

- 2026-12-29：接收队友 B（`feature/knowledge-assets` 至 `09311ec`，23 个提交）与队友 C（`feature/frontend-ai` 至 `c30d095`，4 个提交）的推送。审计结论：B 分支后端 `mvn test` 6/6、前端构建通过，C 分支前端构建通过；两分支仅在 `views/{ai,dashboard,growth,search}` 四个文件上冲突（B 做 Aurora 全站主题时改写过这四页，C 独立实现了完整版本），其余可自动合并。新建整合基准分支 `integration/stage3`（= `09311ec`）并推送；在 `docs/team-assignment.md` 新增第 8 节「阶段三任务清单」（审计、D11～D16、T3-1～T3-8、整合流程）并发布阶段三任务：C 负责解决四页冲突（保留自己功能 + 套 Aurora 视觉），B 负责补发 8 项实现细节清单、用 `MarkdownPreview` 替换自研 `MarkdownView`、提供 M3～M5 冒烟用例表，队长负责合并验证、文档收口、P7 全栈 deploy、MySQL 8 ngram 复测与 AC 验收留证汇总。
- 2026-12-29（下午）：队长阶段三任务推进。① 合入队友 B 分支（合并提交 `2590e10`）后完成后端全量冒烟：新增 `smoke_m3_m5.py`（157 项，覆盖 API-16～28、40～42、G-02～04、G-07、G-08 与 AC-06/API-28 检索联动，含跨用户 40301、乐观锁 40901、Bug 状态相邻流转、知识↔项目双写与删除清理），157/157 通过；回归 `smoke_m2_m8.py` 109/109、`smoke_link_sync.py` 13/13 通过；`mvn test` 6/6。② T3-7：在本机 MySQL 8.0.44（`ngram_token_size=2`、`memory_item.ft_memory_search WITH PARSER ngram`）复测 AC-06 中文检索、草稿/归档隔离、单字降级与 API-28 相似推荐，通过。③ T3-6：补齐 P7 全栈部署——`backend/Dockerfile`、`frontend/Dockerfile`、`frontend/nginx/default.conf`、`deploy/docker-compose.yml`、`deploy/.env.example`，`docker compose -f deploy/docker-compose.yml config` 通过（本机 Docker daemon 未运行，未实机 up）；`deploy/README.md`、`docs/setup.md` 3.3、根 `README.md` 同步。④ T3-8：新增 `docs/acceptance.md`（AC-01～AC-09 接口级证据、MySQL 8 ngram 复测记录与页面级待补清单）。待队友 C 解决四页冲突、队友 B 完成 T3-3 后做前端合入、删除 `api/aurora.ts` 与页面级验收。
- 2026-12-29（16:00）：一次性发布剩余全部任务——`docs/team-assignment.md` 新增第 9 节「最终冲刺任务书」：里程碑 M1～M4（12-31 冲突解决 / 01-02 代码冻结 / 01-04 验收留证 / 01-05 交付收口）、队友 B 任务 B-1～B-8、队友 C 任务 C-1～C-8、队长任务 K-1～K-9、交付物清单、缺陷响应与合并规则、通用协作规范、风险与兜底方案。自此 P7 剩余工作全部有主、有期限、有验收口径。
- 2026-12-29（16:00～16:40）：一次性发布剩余全部任务并推进队长任务。① `docs/team-assignment.md` 新增第 9 节「最终冲刺任务书」：里程碑 M1～M4（12-31 / 01-02 / 01-04 / 01-05）、队友 B 任务 B-1～B-8、队友 C 任务 C-1～C-8、队长任务 K-1～K-9、交付物清单、缺陷响应与合并规则、通用协作规范、风险与兜底。② K-6/K-9：新增 `docs/demo-script.md`（1 分钟开场 + 3 分钟主线动线 + 2 分钟总结、演示前检查表、问答备用点）与 `docs/presentation-outline.md`（20 页 PPT 大纲与讲稿要点）。③ K-4：启动 Docker Desktop 后实机跑通全栈（`deploy/docker-compose.yml` + 新增 `deploy/docker-compose.prebuilt.yml` 快速构建覆盖），三容器 healthy，`/api/health` 经 Nginx 返回 UP，前端 history 回退 200，管理员重建索引 12 条，中文检索分组命中，SSE 首事件 0.101s 到达（未缓冲）；同时为 `backend/Dockerfile` 增加阿里云 Maven 镜像参数以缓解容器内依赖下载慢的问题。
- 2026-12-31（上午）：阶段三收口与最终交付。① 合并队友 B 分支（`4a39b83`，含 T3-3 交接材料、8 项实现细节清单、5.2 差异核对、AC 页面级证据与 11 张 ASCII 截图、索引一致性自查、最终自测报告、合并风险报告）与队友 C 分支（`4222135`，唯一冲突 `components/MarkdownPreview.vue` 取 C 版以适配 Aurora 主题变量）；按 B 的风险报告取 B 版的知识详情与记忆图谱，满足 D14 与 D16。② K-2 删除 `frontend/src/api/aurora.ts`（零引用）；K-1 复验 `mvn test` 6/6、冒烟 109 + 13 + 157 全绿、`npm run build` 通过。③ K-4 重启 Docker Desktop 后用合并后代码实跑全栈：mysql/backend/frontend 三容器 healthy，`/api/health` 经 Nginx 返回 UP，前端 9 条路由（含 `/memory-graph`）全部 200，管理员重建索引 12 条，中文检索按知识/Bug 分组命中，SSE `text/event-stream` 首事件 0.136s。④ K-3 按 B 的实读核对修正 `docs/api.md` 5.2 三处口径（API-24 不刷新索引、API-26 status 可取 0～3、G-07 递归删子分类）并补 API-28 评分公式；`docs/acceptance.md` 新增 §2.10 页面级证据汇总；`docs/team-assignment.md` 新增 §9.9 完成状态与收口遗留清单。⑤ K-6/K-9 的演示脚本与 PPT 大纲随本轮复核；K-7 验收文档定稿；K-8 `main` 前移并打 tag `v0.1.0`，发布说明见 `docs/release-notes-v0.1.0.md`。遗留：AC-01/02 与 AC-07/08 页面截图、队友 C 的 C-4/C-8 交付物、答辩 PPT 正文与讲稿终稿。
- 2026-12-31（上午续）：补齐队长侧收尾。① 内置浏览器实机验证合并后版本：登录 `demo` 后巡检 9 条路由，控制台错误 0、网络 4xx/5xx 0；工作台统计（2 进行中项目 / 2 待办任务 / 3 知识条目 / 1 已解决 Bug）、全局检索 `Redis` 命中 4 条并按项目/知识/Bug 分组 + `<mark>` 高亮、个人成长累计投入 2 小时 35 分钟与目标 60%/100%，确认 D12「C 功能 + B 视觉」叠加完成。② 新增 `docs/defense-script.md` 答辩讲稿全文（第一人称陈述句，8～10 分钟节奏）。③ `main` 已前移并打 tag `v0.1.0`，发布说明 `docs/release-notes-v0.1.0.md`。
- 2026-12-31（上午续）：完成公网部署。腾讯云轻量应用服务器（Ubuntu 24.04.2 / 2 核 / 1.6 GiB 内存）采用原生方案（MySQL 8.0.46 + Nginx 1.24 + JRE 21 systemd 服务），因内存较小未用 Docker 全栈。流程：安装运行时 → 建 `devos` 库与应用账号并导入 schema/seed（19 表 + ngram 全文索引，ngram_token_size=2）→ 上传后端 jar 与前端 dist → 写 `/etc/devos/devos.env`（JWT_SECRET/DB 口令随机生成，仅存服务器、640 权限）→ systemd `devos-backend`（以系统用户 devos 运行，仅监听 127.0.0.1）→ Nginx 站点（静态托管 + `/api` 反代、SSE 关闭缓冲）→ 公网 `http://47.109.187.60` 验证通过（首页 200、9 条路由 200、浏览器 0 控制台错误、检索分组命中、SSE 首事件 0.189s、8080/3306 未对外）→ 轮换公开演示口令（种子口令返回 40101）→ 配置每日 03:15 数据库备份（保留 7 天）→ 新增 `deploy/PUBLIC-DEPLOY.md` 记录拓扑、配置样例、运维手册与验证记录。
- 2026-12-31（下午）：实现前端功能引导（A+C+D 零依赖版），未引入任何第三方 tour 库。① 新增 `frontend/src/guide/guideContent.ts` 作为界面引导的单一内容来源（11 个章节：开始使用、项目、知识库、代码资产、Bug 实验室、全局检索、AI 助手、记忆图谱、个人成长、设置与账号、常见问题），每章含 3 条要点、受限 Markdown 正文与（部分）公网实机配图，内容与 `docs/user-guide.md` 同源。② 新增 `frontend/src/components/GuideDrawer.vue`（顶栏常驻入口：目录 + 正文 + 配图 + 上下节导航）、`frontend/src/components/GuideHelp.vue`（顶栏页标题旁的 **?** 气泡，按当前路由给出该页 3 条要点）、`frontend/src/components/GuideLink.vue`、`frontend/src/stores/guide.ts`（Pinia store，读写 localStorage 键 `devos.guide.done`，不入库）。③ 扩展 `components/EmptyState.vue` 新增 `suggestions` 与 `guideSection` 两个可选 prop，空状态统一给出「下一步做什么」的具体建议与「查看使用指南」入口；把项目、知识、代码、Bug 四个列表页的 `el-empty` 统一换成 `EmptyState`，并在 dashboard / growth / search / ai 的空态补建议。④ 设置页新增「使用指南」标签页（打开指南、重置引导标记、查看已读章节）。⑤ 配图从 `docs/images/` 压缩到 `frontend/public/guide/`（PNG→JPEG、1920→1280 宽、单张 63～88 KB，合计约 440 KB）。⑥ 验证：`npm run build`（vue-tsc --noEmit && vite build）通过；Docker 全栈实机用浏览器巡检——首次进入自动弹出抽屉、目录 11 项切换、Markdown 标题/列表/代码块正确渲染（先转义后白名单）、配图加载 200、localStorage 标记写入与重置、7 条路由的 **?** 气泡按路由给出对应要点、空态「查看使用指南」能定位到对应章节、控制台错误 0、失败请求 0。⑦ `docs/user-guide.md` 新增第 8 节「界面内引导」说明三处入口与同源约定。
- 2026-12-31（上午续）：补齐新手上手教程。新增 `docs/user-guide.md`（面向第一次接触 DevOS 的使用者：DevOS 是什么、三种启动方式（公网体验 / Docker 一键 / 本地源码）、5 分钟初始化（建项目→写知识→分类标签→关联代码与 Bug→重建索引）、8 个模块分步用法、3 条典型工作流、概念速查、10 条 FAQ、延伸文档指引），并配 10 张公网实机截图（`docs/images/`，含工作台、项目、知识列表与详情、代码资产、Bug 实验室、检索结果、AI 助手、个人成长、记忆图谱）。
