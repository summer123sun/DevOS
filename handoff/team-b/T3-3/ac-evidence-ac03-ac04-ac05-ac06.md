# AC 留证（队友 B）：AC-03 / AC-04 / AC-05 + AC-06 知识检索条目

> 供队长补入 `docs/acceptance.md` §2.3～2.6 与第 3 节「待补证据（页面级 / 实机）」中队友 B 负责的两行。
> 说明：接口级证据沿用队长在 MySQL 8 + ngram 环境的 `smoke_m3_m5.py` 157/157 实测（`docs/acceptance.md` §2.3～2.6）；本文补齐**页面级实机证据**与 AC-06 知识侧检索条目。
> 文件名按最终任务书 §9.7 统一为 ASCII。

## 环境与账号

| 项 | 内容 |
| --- | --- |
| 本机页面级环境 | Windows 11 + Git Bash；Node 22.22.2 / npm 10.9.7；前端 Vite `http://localhost:5173`（`frontend/.vite/smoke.config.ts` 代理 `/api` → 18080）；后端 Spring Boot jar 监听 18080；数据库 XAMPP MariaDB 10.4.14；浏览器 Chromium（agent-browser 0.27.0） |
| 本机环境限制 | MariaDB 10.4 不支持 `WITH PARSER ngram`，`memory_item.ft_memory_search` 未建立；因此英文/单字词检索走降级路径，API-28 相似推荐在 MATCH 异常时降级返回 `[]`。**中文 ngram 全文检索与 API-28 正式验收以队长机 MySQL 8.0.44（`ngram_token_size=2`）为准** |
| 接口级权威环境 | 队长机：MySQL 8.0.44（库 `devos`，`ngram_token_size=2`，`FULLTEXT ... WITH PARSER ngram`）；JDK 21.0.7 + Maven 3.9.16；`smoke_m3_m5.py` 157/157、`smoke_link_sync.py` 13/13、`smoke_m2_m8.py` 109/109 全通过 |
| 测试账号 | 本机页面级使用 seed 演示账号 `demo` / `Demo@123456`（仅本地留证，未写入仓库）；队长接口冒烟使用自建随机临时账号（A/B 双账号，结束按表清理） |
| 页面操作副作用 | 知识详情浏览计数 +1（Spring Security 条目 14→15）；JWT 代码片段复制计数 6→7；临时 Markdown 验证条目创建后已由 G-02 逻辑删除，demo 可见列表恢复 6 条 |

---

## AC-03 技术知识库（M3）

- **环境**：同上（本机页面级 + 队长机接口级）。
- **测试账号**：`demo` / `Demo@123456`（页面级）；随机 A/B 临时账号（接口级）。
- **步骤**：
  1. 登录后在侧栏进入「知识库」，查看列表（分类树、状态/标签/排序筛选、分页）与 6 条知识数据。
  2. 点击「Spring Security + JWT 无状态鉴权要点」进入详情，观察正文渲染、标签、关联项目、相关记录与浏览计数；再次从「Redis 缓存穿透、击穿与雪崩的区别」进入详情。
  3. 通过 API-17 创建一条含 `##` 标题、`**粗体**`、`` `行内代码` ``、`` ```java ``` `` 代码块、无序列表与 `<script>alert("xss")</script>` 的临时知识，打开详情页验证 `components/MarkdownPreview.vue`（D14 统一后）的白名单渲染与 XSS 转义；随后调用 G-02 删除该临时条目。
  4. 接口级：按 `smoke_m3_m5.py` M3 段落执行分类（G-07/API-19）、标签（G-08）、知识（API-16～18、20、21、40、G-02）全部断言。
- **预期**：列表仅展示本人数据；详情累加 `viewCount`、返回正文与关联；Markdown 按白名单渲染且原始 HTML/脚本转义为纯文本；分类最多三层、count 仅统计直接归属未删条目；乐观锁过期 40901；跨用户/不存在 40301；参数错 40001；删除后详情不可访问且索引与关联清理。
- **实际**：
  - 页面级：知识列表展示 6 条本人条目；详情正常展示正文、状态、关联项目「DevOS 个人知识工作台」与相关记录；`viewCount` 由 14 累加至 15。
  - Markdown 统一验证（D14）：`## 白名单渲染验证` 渲染为 `<h2>`、`**粗体**` 为 `<strong>`、行内与代码块为 `<code>/<pre>`、列表为 `<ul>/<li>`；`<script>alert("xss")</script>` 以纯文本显示，**未执行脚本**。
  - 接口级（队长机）：M3 约 70 项断言全部 PASS，含三层分类/重名 40901/跨用户 40301、标签默认色与重名 40901、API-21 写 `memory_link` 并双写 `knowledge_item.project_id`、G-02 软删与索引清理。
- **截图或接口证据**：
  - `handoff/team-b/T3-3/screenshots/ac03-knowledge-list.png`
  - `handoff/team-b/T3-3/screenshots/ac03-knowledge-detail-markdown.png`
  - `handoff/team-b/T3-3/screenshots/ac03-markdownpreview-whitelist.png`
  - `docs/acceptance.md` §2.3；`smoke_m3_m5.py` M3 段落

---

## AC-04 代码资产库（M4）

- **环境**：同上。
- **测试账号**：`demo` / `Demo@123456`（页面级）；随机 A/B 临时账号（接口级）。
- **步骤**：
  1. 进入「代码资产」，查看左侧片段列表（语言/标签/关键词筛选、排序、分页）与右侧代码预览。
  2. 对「JWT 认证过滤器骨架」点击「复制」，观察列表复制计数变化与提示；再点击「详情」查看完整代码、复制次数、所属项目与相关记录。
  3. 接口级：按 `smoke_m3_m5.py` M4 段落执行保存/非法语言/空代码/超长校验/列表不含正文/复制计数递增/乐观锁/删除与跨用户断言。
- **预期**：列表按语言/标签/关键词取交集且不含正文；复制接口返回 `{code,content,copyCount}` 并使 `copy_count+1`，详情页同步；非法语言/超 20 万字符 40001；版本过期 40901；跨用户/不存在 40301。
- **实际**：复制前列表显示「6 次复制」，点击复制后变「7 次复制」，详情同步显示「7 次复制」与完整 Java 代码（262 字符）、所属项目「DevOS 个人知识工作台」；接口级全部 PASS。
- **截图或接口证据**：
  - `handoff/team-b/T3-3/screenshots/ac04-snippet-list-before-copy.png`
  - `handoff/team-b/T3-3/screenshots/ac04-snippet-list-after-copy.png`
  - `handoff/team-b/T3-3/screenshots/ac04-snippet-detail.png`
  - `docs/acceptance.md` §2.4；`smoke_m3_m5.py` M4 段落

---

## AC-05 Bug 经验实验室（M5）

- **环境**：同上。
- **测试账号**：`demo` / `Demo@123456`（页面级）；随机 A/B 临时账号（接口级）。
- **步骤**：
  1. 进入「Bug 实验室」，查看列表（项目/状态/关键词筛选、排序、分页）与「方案」列标记。
  2. 点击「Redis 连接超时导致缓存穿透误判」进入详情，检查现象—复现—原因—方案四段、方案表单（根本原因/解决步骤/参考链接/已验证）、状态流转提示与「相似历史问题」「转为知识条目」入口。
  3. 接口级：按 `smoke_m3_m5.py` M5 段落执行登记、状态单向相邻流转、API-27 方案 upsert、API-28 相似推荐、跨用户与删除断言。
- **预期**：详情展示四段与已沉淀方案；状态仅允许 0→1→2→3 单向相邻流转，跳级/回退 40901；提交方案置状态 2 并写 `resolvedAt`；相似推荐 ≤5 条、排除自身、带 `/bugs/{id}` 路由；跨用户 40301。
- **实际**：页面级四段与「已验证」方案完整显示，状态区提示「仅允许单向相邻流转 0→1→2→3」，「相似历史问题」显示「暂无相似问题」（本机 demo 仅 1 条 Bug，且 MariaDB 不支持 ngram）；接口级在队长机 MySQL 8 + ngram 环境全部 PASS，API-28 命中同主题 Bug（≤5 条、排除自身、带路由）。
- **截图或接口证据**：
  - `handoff/team-b/T3-3/screenshots/ac05-bug-list.png`
  - `handoff/team-b/T3-3/screenshots/ac05-bug-detail.png`
  - `docs/acceptance.md` §2.5；`smoke_m3_m5.py` M5 段落

---

## AC-06 知识检索条目（队友 B 负责部分）

- **环境**：同上（本机页面级验证索引检索与跳转；中文 ngram 与归档/草稿/跨用户隔离以队长机 MySQL 8 实测为准）。
- **测试账号**：`demo` / `Demo@123456`（页面级）；随机 A/B 临时账号（接口级）。
- **步骤**：
  1. 进入「全局检索」，点击快捷词「JWT」（或输入关键词检索），观察按类型分组的命中结果。
  2. 点击「知识」类型筛选，只保留知识分组；再点击命中条目「Spring Security + JWT 无状态鉴权要点」，验证从检索结果关联打开知识详情。
  3. 接口级（`smoke_m3_m5.py` AC-06 段落）：发布知识写索引后中文检索命中、跨用户不可见、草稿不可检索、归档默认不可见且 `includeArchived=true` 可见、代码片段与 Bug 保存后可检索且删除后不命中、`type=knowledge,snippet,bug` 合并检索、单字降级 LIKE。
- **预期**：检索命中已发布知识并正确分组；点击命中条目跳转对应知识详情且显示关联项目；索引与业务数据按用户隔离，草稿/归档口径正确。
- **实际**：页面级检索「JWT」命中「知识」分组的「Spring Security + JWT 无状态鉴权要点」与「代码」分组的「JWT 认证过滤器骨架」；筛选「知识」后仅剩该条；点击后成功打开知识详情页并显示关联项目「DevOS 个人知识工作台」。接口级 9 项 AC-06 断言在队长机 MySQL 8 + ngram 下全部 PASS。
- **截图或接口证据**：
  - `handoff/team-b/T3-3/screenshots/ac06-search-knowledge-results.png`
  - `handoff/team-b/T3-3/screenshots/ac06-search-type-filter.png`
  - `handoff/team-b/T3-3/screenshots/ac06-search-open-knowledge-detail.png`
  - `docs/acceptance.md` §2.6；`smoke_m3_m5.py` AC-06 段落

---

## 汇总：截图文件清单（均在 `handoff/team-b/T3-3/screenshots/`）

| 文件 | 对应验收 |
| --- | --- |
| `ac03-knowledge-list.png` | AC-03 页面 |
| `ac03-knowledge-detail-markdown.png` | AC-03 页面 |
| `ac03-markdownpreview-whitelist.png` | AC-03 / D14 |
| `ac04-snippet-list-before-copy.png` | AC-04 页面 |
| `ac04-snippet-list-after-copy.png` | AC-04 复制计数 |
| `ac04-snippet-detail.png` | AC-04 页面 |
| `ac05-bug-list.png` | AC-05 页面 |
| `ac05-bug-detail.png` | AC-05 页面 |
| `ac06-search-knowledge-results.png` | AC-06 知识检索 |
| `ac06-search-type-filter.png` | AC-06 知识检索 |
| `ac06-search-open-knowledge-detail.png` | AC-06 关联打开 |
