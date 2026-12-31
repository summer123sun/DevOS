# DevOS 验收记录与证据（AC-01～AC-09）

更新时间：2026-12-29　维护：队长
环境：Windows 11 + Git Bash；MySQL 8.0.44（本机 `127.0.0.1:3306`，库 `devos`，`ngram_token_size=2`，`memory_item.ft_memory_search` 为 `FULLTEXT ... WITH PARSER ngram`）；JDK 21.0.7 + Maven 3.9.16；Node 24.14.0；Docker 29.9.3（daemon 未运行）。

口径：本表按《DevOS-AI开发执行交接包》第 12 节要求逐项记录环境、账号、步骤、预期、实际与证据。接口证据来自自动化冒烟脚本（复现方式见文末）；**页面截图 / 浏览器实机证据待前端分支合并后由各负责人在第 3 节补齐**。

## 1. 总览

| 编号 | 验收内容 | 当前状态 | 证据 |
| --- | --- | --- | --- |
| AC-01 | 账户与数据隔离 | 接口级通过 | §2.1；`smoke_m1.py` 32/32（2026-12-24），`smoke_m2_m8.py` 109/109、`smoke_m3_m5.py` 157/157（2026-12-29 回归） |
| AC-02 | 项目管理 | 接口级通过；页面级待补 | §2.2；`smoke_m2_m8.py` 109/109 |
| AC-03 | 技术知识库 | 接口级通过 | §2.3；`smoke_m3_m5.py` M3 段落 |
| AC-04 | 代码资产库 | 接口级通过 | §2.4；`smoke_m3_m5.py` M4 段落 |
| AC-05 | Bug 经验实验室 | 接口级通过 | §2.5；`smoke_m3_m5.py` M5 段落 |
| AC-06 | 记忆引擎与搜索 | 接口级通过（MySQL 8 + ngram 已复测）；`/memory-graph` 页面级待补 | §2.6 |
| AC-07 | AI 助手 | 后端接口级通过；页面级待补 | §2.7；`smoke_m2_m8.py` M7 段落 |
| AC-08 | 工作台、成长与导出 | 后端接口级通过；页面级待补 | §2.8；`smoke_m2_m8.py` M8 段落 |
| AC-09 | 部署与基础可用性 | 本地运行通过；Docker 全栈配置已提供（`docker compose config` 通过，未实机 up） | §2.9 |

## 2. 分项记录

### 2.1 AC-01 账户与数据隔离

- 测试账号：`smoke_m1.py` 与 `smoke_m2_m8.py`、`smoke_m3_m5.py` 各自生成随机临时账号（如 `smokta####` / `smoktb####`），结束按表顺序清理，库内仅保留 `admin`、`demo`。
- 步骤与预期：注册 → 登录 → 错误凭据被拒 → 修改资料/密码/偏好；A 创建项目/任务/知识/代码/Bug 后，B 用自己 token 访问 A 的任何资源均返回 40301；B 的列表不包含 A 的数据。
- 实际：M1 冒烟 32/32 通过；2026-12-29 回归 `smoke_m2_m8.py` 109/109、`smoke_link_sync.py` 13/13、`smoke_m3_m5.py` 157/157 全部通过，其中每个模块均有“跨用户 → 40301”断言（知识详情/修改/删除/改标签/关联、片段详情/复制/修改/删除、Bug 详情/修改/方案/相似推荐、分类/标签修改删除）。
- 备注：**页面级待补**——登录页与两个账号的隔离演示截图。

### 2.2 AC-02 项目管理

- 环境与账号：同上（临时账号 + 自建项目）。
- 步骤与预期：项目状态机 0→1→2→3→1、任务状态机、版本号乐观锁、项目软删改名 `原名#del#{id}`、开发日志手工可改可删而系统事件返回 40901、项目概览统计与关联计数一致、解除关联时概览计数回落。
- 实际：`smoke_m2_m8.py` 109/109 通过（含跨用户 40301、概览计数、状态机非法流转 40901）；`smoke_link_sync.py` 13/13 通过（概览 `knowledgeCount` 随双写/解除从 0→1→0 保持一致）。
- 备注：**页面级待补**——项目列表/详情、任务与日志弹窗、刷新后数据仍存在的截图。

### 2.3 AC-03 技术知识库（M3，队友 B 实现，队长冒烟）

- 步骤与预期（`smoke_m3_m5.py`）：
  - 分类（G-07/API-19）：三层分类可建，第四层 40001；同父级重名 40901；父级属于他人 40301；跨用户改/删 40301；分类树嵌套正确；`count` 仅统计直接归属且未删除条目（C1=1、C2=1 不含子分类 C3、C3=1），删除条目后 C3 计数回 0；删除分类后条目 `category_id` 置空。
  - 标签（G-08）：新建默认色 `#2B5797`；重名 40901；颜色格式非法 40001；列表仅本人；跨用户删除 40301；删除标签仅解除关联不删正文。
  - 知识（API-17/40/16/18/20/21/G-02）：新建默认 status=1、草稿 0、归档 2；状态越界 40001；sourceType=2 走本接口 40001；空标题/超 120 字/空正文 40001；引用他人分类/项目/标签 40301；列表按状态/分类/项目/标签/关键词/中文关键词筛选正确，非法排序 40001，分页切片正确；详情返回正文与标签，浏览累加 `viewCount`；版本过期 40901、正常更新版本 +1、`projectId=0` 清空归属；标签全量替换/清空/他人标签 40301；API-21 写 `memory_link` 且双写 `knowledge_item.project_id`，重复关联 40901，非法 relation 40001，关联他人项目 40301；G-02 软删 `deleted=1`、清理 `knowledge_tag`/`memory_link`/`memory_item` 索引、概览计数回落。
- 实际：全部通过（M3 段落合计约 70 项断言全部 PASS）。
- 备注：**页面级待补**——知识列表/详情三栏与受限 Markdown 渲染截图、标签选择与分类树交互。

### 2.4 AC-04 代码资产库（M4，队友 B 实现，队长冒烟）

- 步骤与预期：保存 java/sql 片段；非法语言 40001；空代码 40001；标题超 150 字 40001；引用他人项目/标签 40301；列表不含代码正文、按语言/标签/关键词筛选正确、非法排序 40001；详情返回完整代码；复制接口返回正文且 `copyCount` 递增（1→2，详情同步为 2），跨用户复制 40301；更新版本过期 40901，`projectId=0` 清空归属；删除后详情 40301、列表不含；另一用户列表 total=0。
- 实际：全部通过。
- 备注：**页面级待补**——代码列表/详情、一键复制计数与语言筛选截图。

### 2.5 AC-05 Bug 经验实验室（M5，队友 B 实现，队长冒烟）

- 步骤与预期：登记 Bug 默认 status=0、`hasSolution=false`；空标题/超 200 字/状态越界 40001；引用他人项目 40301；列表按项目/关键词/排序筛选正确；详情无方案时 `solution=null`；状态单向相邻流转（0→2 跳级 40901、0→1 通过、1→0 回退 40901、1→2 写 `resolvedAt`、2→3 通过）；版本过期 40901；API-27 提交原因与解决方案后状态置 2 且 `hasSolution=true`、详情 `solution.cause/verified` 与 `resolvedAt` 正确、再次提交为 upsert 更新、已关闭 Bug 提交 40901；API-28 相似推荐返回 ≤5 条、不含自身、命中同主题记录且 `route=/bugs/{id}`；跨用户访问/修改/方案/相似推荐均 40301；删除后详情 40301 且列表数量正确。
- 实际：全部通过（API-28 在 MySQL 8 + ngram 环境通过）。
- 备注：**页面级待补**——Bug 列表/四段详情/方案提交/相似问题截图。

### 2.6 AC-06 记忆引擎与搜索（MySQL 8 + ngram 复测，2026-12-29）

- 环境证据（本机 MySQL 8.0.44 `devos` 库）：
  - `SHOW VARIABLES LIKE 'ngram_token_size'` → **2**；
  - `SHOW CREATE TABLE memory_item` → `FULLTEXT KEY ft_memory_search (search_text) WITH PARSER ngram`；
  - `memory_item` 共 12 条（seed 重建后：项目 2、知识 3、代码 2、Bug 1 + 冒烟/演示重建数据）。
- 步骤与预期（`smoke_m3_m5.py` AC-06 段落）：
  - 发布知识写入索引后中文检索命中（ngram 二元组）；
  - 跨用户检索不可见；
  - 草稿不可检索；归档默认不可见，`includeArchived=true` 可见；
  - 代码片段与 Bug 保存后入索引可检索，删除后不再命中；
  - `type=knowledge,snippet,bug` 多类型合并检索返回 200；
  - 单字词（如“锁”）降级 LIKE 返回 200。
- 实际：9 项 AC-06 断言全部 PASS；`smoke_m2_m8.py` 中 M6 检索分组/高亮/单字降级/重建索引等 109 项回归通过。
- API-28 相似问题推荐：在 MySQL 8 ngram 下返回同主题 Bug（≤5 条、排除自身、带 `/bugs/{id}` 路由），跨用户 40301；与 M6 索引内容一致（`memory_item` obj_type=4 条目存在）。
- 备注：**页面级待补**——全局搜索页（分组/高亮/类型筛选/归档开关）、`/memory-graph` 记忆图谱页。

### 2.7 AC-07 AI 助手

- 实际（接口级，`smoke_m2_m8.py` M7 段落）：SSE 事件流 `meta/delta/done/error`（chunk 28 字）；基于已保存资料回答并返回引用来源；资料不足返回固定提示且不调用模型；`#mock-timeout` 返回 50301；限流 20 次/分钟；会话 CRUD / summary / save（保存产生 `source_type=2,status=0` 草稿）。
- 备注：**页面级待补**——AI 助手页流式输出、停止生成、引用来源展示、确认保存弹窗。

### 2.8 AC-08 工作台、成长与导出

- 实际（接口级，`smoke_m2_m8.py` M8 段落）：工作台聚合统计与真实数据一致；学习目标/记录 CRUD（每条记录进度 +10%，单调不减）；`/api/export` 直接返回 JSON 附件（`devos-{username}-{yyyyMMdd-HHmmss}.json`），不含 `password_hash`/`user_id`/token；`/api/admin/stats` 仅管理员可访问；`/api/admin/index/rebuild` 事务内清空重建。
- 备注：**页面级待补**——工作台统计卡、成长页图表与目标状态、导出下载。

### 2.9 AC-09 部署与基础可用性

- 本地方式（已多次实测）：`schema.sql` 在 MySQL 8.0.44 实跑（19 表 + ngram 索引）；`seed.sql` 实跑；后端 `mvn test` 6/6、`mvn package` 成功、`java -jar` 启动后 `/api/health` 返回 `code=0, status=UP, db=UP`；前端 `npm run build` 通过。
- Docker 全栈（2026-12-29 新增）：`backend/Dockerfile`、`frontend/Dockerfile`、`frontend/nginx/default.conf`、`deploy/docker-compose.yml`（mysql + backend + frontend）、`deploy/.env.example`；`docker compose -f deploy/docker-compose.yml config` 解析通过（exit 0）。
- Docker 全栈实跑（2026-12-29 16:32～16:40，Docker Desktop 已启动）：`docker compose -f deploy/docker-compose.yml -f deploy/docker-compose.prebuilt.yml up -d --build` 成功，`mysql` / `backend` / `frontend` 三容器均为 `healthy`；`http://localhost:8088/api/health` → `code=0, status=UP, db=UP`；`/` 与 `/knowledge` 返回 200（Vue Router history 回退正常）；容器内 `devos` 库 19 张表、账号 admin/demo 就绪；管理员重建索引得 `{project:2, knowledge:3, snippet:2, bug:1, learningRecord:4, total:12}`；中文检索「缓存穿透」按「知识 / Bug」分组各命中 1 条；`POST /api/ai/chat` 经 Nginx 返回 `text/event-stream;charset=UTF-8` + `Transfer-Encoding: chunked`，事件序列 `meta → delta×N → done`，**首个事件 0.101s 到达**（证明 Nginx 未缓冲 SSE）。
- 已知限制：容器内 Maven 直连中央仓库较慢，`backend/Dockerfile` 默认改用阿里云镜像并提供 `deploy/docker-compose.prebuilt.yml` 快速路径（本机 `mvn package` 后直接用 jar 构建镜像）。

### 2.10 页面级证据汇总（2026-12-31 收口）

| 证据 | 位置 | 说明 |
| --- | --- | --- |
| AC-03 技术知识库页面 | `handoff/team-b/T3-3/screenshots/ac03-knowledge-list.png`、`ac03-knowledge-detail-markdown.png`、`ac03-markdownpreview-whitelist.png` | 知识列表与详情；D14 统一后的 `MarkdownPreview` 白名单渲染实测：标题→`<h2>`、粗体→`<strong>`、代码块→`<pre>`、`<script>alert("xss")</script>` 以纯文本显示未执行；浏览计数 14→15 |
| AC-04 代码资产库页面 | `handoff/team-b/T3-3/screenshots/ac04-snippet-list-before-copy.png`、`ac04-snippet-list-after-copy.png`、`ac04-snippet-detail.png` | 复制计数 6→7 且详情同步；完整 Java 代码与所属项目正确 |
| AC-05 Bug 经验实验室页面 | `handoff/team-b/T3-3/screenshots/ac05-bug-list.png`、`ac05-bug-detail.png` | 四段详情（现象—复现—原因—方案）、方案表单与「仅允许单向相邻流转 0→1→2→3」提示 |
| AC-06 知识检索条目 | `handoff/team-b/T3-3/screenshots/ac06-search-knowledge-results.png`、`ac06-search-open-knowledge-detail.png`、`ac06-search-type-filter.png` | 检索结果、跳转详情与类型筛选 |
| AC-01/AC-02 页面 | 队长（待补截图） | 项目列表/详情、任务与日志弹窗 |
| AC-07/AC-08 页面 | 队友 C（待补） | 队长侧接口级证据：SSE 经 Nginx `text/event-stream` 首事件 0.136s、事件序列 `meta→delta×N→done`；`/api/dashboard`、`/api/goals`、`/api/export` 由 `smoke_m2_m8.py` 109 项覆盖；前端路由 `/ai`、`/dashboard`、`/growth`、`/search` 在 Nginx 下均返回 200 |
| 全栈实机 | 队长 | Docker 三容器 `healthy`；`/api/health` → UP；`/`、`/knowledge`、`/snippets`、`/bugs`、`/ai`、`/dashboard`、`/growth`、`/search`、`/memory-graph` 全部 200（history 回退正常）；构建产物含 `aurora`、`MemoryGraphView`、`DashboardView` 分包 |

### 2.11 浏览器实机验证（队长，2026-12-31，合并后版本）

- 环境：Docker 全栈（mysql + backend + frontend），前端 <http://localhost:8088>；内置浏览器（Electron FilePanel）登录演示账号 `demo` / `Demo@123456`。
- 路由巡检：`/projects`、`/knowledge`、`/snippets`、`/bugs`、`/search`、`/ai`、`/dashboard`、`/growth`、`/memory-graph` 共 9 条路由逐页访问，**页面标题正确、浏览器控制台错误 0 条、网络请求无 4xx/5xx**；登录后正确跳转到 `/dashboard`。
- 工作台（AC-08）：统计卡显示 2 个进行中项目、2 个待办任务、3 个知识条目、1 个已解决 Bug；「最近活动」列出学习记录条目与时间戳，与库内数据一致。
- 全局检索（AC-06）：输入 `Redis` 命中 4 条，按类型分组为 项目 2 / 知识 1 / Bug 1，命中词以 `<mark>` 高亮，耗时 13 ms；检索页类型筛选与「包含已归档项目」开关可用，空态文案正确。
- 个人成长（AC-08）：累计投入 2 小时 35 分钟；学习目标「掌握 Spring Security 鉴权流程」进度 60%（2 条记录）、「熟悉 MySQL 索引优化」已��成 100%。
- 视觉：D12 决策落地确认——C 的四页功能与 B 的 Aurora 玻璃主题已叠加完成，工作台欢迎区 D 核心与轨道动画、顶部液态玻璃导航、检索页类型筛选与空态均正常渲染，无样式破损。
- 遗留：本节证据以文字与画面核对为主，页面截图文件未入库（队友 B 已提供 M3～M5 共 11 张页面截图）。


### 2.12 公网部署验证（队长，2026-12-31）

- 环境：腾讯云轻量应用服务器 `Ubuntu-hcxml`（Ubuntu 24.04.2 / 2 核 / 1.6 GiB 内存 / 40 GiB 磁盘），原生部署 MySQL 8.0.46 + Nginx 1.24 + JRE 21（systemd 服务 `devos-backend`），公网 `http://47.109.187.60`。
- 验证项：首页 200；经 Nginx 的 `/api/health` → `status=UP, db=UP`；9 条前端路由全部 200（history 回退正常）；浏览器实机登录后 9 条路由控制台错误 0、接口 4xx/5xx 0；管理员重建索引 12 条；中文检索按知识/Bug 分组命中；SSE 首事件 0.189s（16 个事件，`meta→delta→done`）。
- 暴露面：`ss -ltnp` 确认 80 对外、8080 与 3306 仅监听回环（后端 `SERVER_ADDRESS=127.0.0.1`），外部探测 8080 被拒；每日 03:15 自动备份，备份含 19 张表与账号数据。
- 加固：公开演示口令已在部署当天轮换，种子口令返回 40101；服务器口令、数据库口令与 JWT 密钥不入库。
- 文档：`deploy/PUBLIC-DEPLOY.md`（步骤、配置样例、运维手册）。

### 2.13 界面内功能引导证据（2026-12-31，v0.1.3）

本轮实现 A+C+D 零依赖版界面引导（未引入任何第三方 tour 库，`package.json` 依赖仍为原 6 个）。

| 验证项 | 方法 | 结果 |
| --- | --- | --- |
| 构建 | `npm run build`（vue-tsc --noEmit && vite build） | 通过，无类型错误 |
| 首次自动弹出 | 清除 `devos.guide.done` 后进入 `/dashboard` | 抽屉自动打开，标题「使用指南」，当前章节「开始使用」 |
| 目录完整性 | 读取抽屉目录项 | 11 章（开始使用/项目管理/技术知识库/代码资产/Bug 实验室/全局检索/AI 助手/记忆图谱/个人成长/设置与账号/常见问题） |
| 目录切换 | 点击「Bug 实验室」 | 章节标题切换、页码变 5 / 10、配图切为 `/guide/bugs.jpg` |
| Markdown 渲染 | 切到「技术知识库」 | 4 个标题、5 个列表项、1 个代码块（内容为 `public class Demo {}`）均正确渲染 |
| 配图加载 | 检查 `img.complete && naturalWidth > 0` | 6 张配图全部加载成功，公网 `/guide/dashboard.jpg` 返回 200（91 KB） |
| 本页要点气泡 | 巡检 9 条路由 | 每页均有 **?** 按钮；Bug 页给出「四段结构 / 提交方案自动已解决 / 可转知识条目」，设置页给出「BCrypt / 偏好只影响展示 / AI 开关」 |
| 空状态引导 | 知识库页输入不存在的关键词 | 标题「没有符合条件的知识条目」、3 条下一步建议、「新建知识」+「查看使用指南」两个动作 |
| 空态跳章 | 点「查看使用指南」 | 抽屉打开并定位到「技术知识库」（3 / 11），已读标记写入 |
| 标记持久化 | 读 `localStorage['devos.guide.done']` | `{"opened":true,"sections":["overview","bugs","knowledge"]}` |
| 标记重置 | 设置页「重新显示引导」 | 标记清空为 `{"opened":false,"sections":[]}`，重新进入工作台再次自动弹出 |
| 设置页标签 | 切到「使用指南」标签页 | 面板存在，含「打开使用指南」「重新显示引导」两个按钮与已读章节列表 |
| 控制台与网络 | 公网 9 条路由巡检 | 控制台错误 0、失败请求 0 |
| 公网部署 | 上传新 dist 并原子替换 `/var/www/devos` | 首页与 9 条路由全部 200，`/api/health` 返回 UP + db UP |

留证截图：`docs/images/12-guide-help-bubble.png`（本页要点气泡）、`docs/images/13-guide-drawer.png`（使用指南抽屉），均为公网环境实机截取。

## 3. 待补证据（页面级 / 实机）

| 项 | 负责人 | 内容 |
| --- | --- | --- |
| AC-01/AC-02 页面 | 队长 | **已实机验证**（2026-12-31，见 §2.11）：9 条路由 0 控制台错误、统计与检索数据一致；仅页面截图未入库 |
| AC-03/AC-04/AC-05 页面 + AC-06 知识条目 | 队友 B | **已交付**（2026-12-29）：`handoff/team-b/T3-3/ac-evidence-ac03-ac04-ac05-ac06.md` + 11 张 ASCII 命名截图 |
| AC-06 知识检索条目 | 队友 B | 知识侧搜索结果与关联打开 |
| AC-06 页面 | 队长 | 全局搜索页分组与高亮、`/memory-graph` |
| AC-07/AC-08 页面 | 队友 C | **待补**：C 已交付功能与合并（`b88e4d2`），但未提交页面级截图与最终自测报告；队长已补接口级与页面可达性证据（§2.10） |
| AC-09 容器实跑 | 队长 | Docker Desktop 启动后全栈 `up --build` 冒烟 |

## 4. 复现方式

```bash
# 后端（先导出 schema/seed；JWT_SECRET 每次生成）
export PATH="/d/apache-maven-3.9.16/bin:$PATH"
cd /d/summer/JAVAcode/DevOs/backend && mvn -q -B test && mvn -q -B -DskipTests package
JWT_SECRET="$(openssl rand -hex 32)" java -jar target/devos-backend-0.1.0.jar   # 后台运行，/api/health 为 UP

# 冒烟脚本（位于被 gitignore 的 backend/target 下）
cd ../target
python smoke_m2_m8.py     # 109 项：M1 之外的 M2/M6/M7/M8 回归
python smoke_link_sync.py # 13 项：知识↔项目关联双写
python smoke_m3_m5.py     # 157 项：M3/M4/M5（API-16~28、40~42、G-02~04、G-07、G-08）+ AC-06/API-28
```

脚本说明：每个脚本自建随机临时账号与数据，结束按表顺序清理（`memory_link→memory_item→ai_*→learning_*→bug_*→knowledge_*→code_snippet→tag→knowledge_category→project_*→user_setting→user`），不污染 `admin`/`demo` 演示数据。
