# 队友 B 最终自测报告（交接包第 13 节格式，2026-12-29）

> 范围：M3 技术知识库 / M4 代码资产库 / M5 Bug 经验实验室 + Aurora 主题视觉 + 8 项动效 + 记忆图谱页面 + 最终冲刺任务书 B-1～B-8。
> 分支：`feature/knowledge-assets`（HEAD 推送后与 `origin/feature/knowledge-assets` 一致）；未触碰 C 的四个视图、公共文件、后端业务代码、`docs/` 与数据库。

## 1. 目标完成情况（对应 FR / AC / 任务编号）

| 编号 | 目标 | 完成情况 |
| --- | --- | --- |
| B-1 | 补发阶段 1「8 项实现细节清单」并按 5.2 标差异 | ✅ 已交付 `T3-3/api-5.1-implementation-details.md`；`T3-3/api-5.2-diff.md` 标出 3 处差异及修正建议 |
| B-2 | D14 统一 `MarkdownPreview`、删 `MarkdownView.vue` | ✅ 提交 `31ae989`，知识详情白名单渲染与 XSS 转义实测通过 |
| B-3 | 确认 `api/aurora.ts` 不再被我的文件引用 | ✅ 我的目录零引用（`git grep 'api/aurora'` 仅命中 C 的四页）；C 分支四页已改用 C 的 API 层且零引用。但 C 在 `a293da8` 合并 `integration/stage3` 后重新带回 `api/aurora.ts`、`MarkdownView.vue` 与旧版 `MemoryGraphView.vue`，已按 B-6 上报（`merge-risk-report.md`），由队长 K-1/K-2 处理 |
| B-4 | 页面级 AC 留证，截图文件名 ASCII | ✅ `T3-3/ac-evidence-ac03-ac04-ac05-ac06.md` + 11 张 ASCII 命名截图（`T3-3/screenshots/`），交接材料文件名同步 ASCII |
| B-5 | 索引一致性自查确认清单 | ✅ `T3-3/index-sync-audit.md`：13 个写入入口逐一核对，无遗漏 |
| B-6 | 缺陷值守 | ⏳ 合并后 48 小时内响应队长缺陷单，只改自己目录 |
| B-7 | 交付前自查 | ✅ 无 `console.log`/`debugger`、无硬编码口令或 token、无敏感文件入库；历史提交 `style(...)` 说明见 §7 |
| B-8 | 最终自测报告 | ✅ 本文 |

对应 AC：AC-03（M3 知识）、AC-04（M4 代码）、AC-05（M5 Bug）、AC-06（知识检索条目）页面级留证 + 队长 MySQL 8 接口级证据齐备。

## 2. 新增 / 修改文件清单

**本分支前端源码（相对 `origin/main` 共 33 个文件）**

| 类别 | 文件 |
| --- | --- |
| M3/M4/M5 业务页与 API | `api/{knowledge,snippet,bug}.ts`；`views/knowledge/{KnowledgeView,KnowledgeDetailView}.vue`；`views/snippet/{SnippetView,SnippetDetailView}.vue`；`views/bug/{BugView,BugDetailView}.vue` |
| 记忆图谱与项目微调 | `views/memory/MemoryGraphView.vue`；`views/project/{ProjectListView,ProjectDetailView}.vue` |
| 公共组件（D14 原样引入） | `components/MarkdownPreview.vue`（来自 C 交付版本，未改）；自研 `views/knowledge/MarkdownView.vue` 已删除 |
| Aurora 主题与动效 | `assets/styles/{aurora,global,variables}.css`、`main.ts`、`App.vue`、`components/AuthShell.vue`、`layouts/MainLayout.vue`、`router/index.ts`、`motion/{AuroraBackdrop,FlipExpand,GlassDock,OverviewLauncher,PerspectiveCarousel,directives.ts,motion.css}` |
| 其余页面视觉（D12 决策归 C 回填功能） | `views/{ai,dashboard,growth,search}/*.vue`、`api/aurora.ts`（本分支仍存在，我零引用，由队长清理） |

**交接材料（`handoff/team-b/`，全部 ASCII 文件名）**

| 文件 | 说明 |
| --- | --- |
| `T3-3/api-5.1-implementation-details.md` | 8 项维度 × 27 端点实现细节清单 |
| `T3-3/api-5.2-diff.md` | 与 `docs/api.md` 5.2 的 3 处差异及修正建议 |
| `T3-3/m3-m5-smoke-cases.md` | 27 端点 × 5 类场景 + AC-06 检索联动 |
| `T3-3/ac-evidence-ac03-ac04-ac05-ac06.md` | AC 页面级留证（环境/账号/步骤/预期/实际/证据） |
| `T3-3/index-sync-audit.md` | 13 个写入入口索引一致性确认清单 |
| `T3-3/screenshots/*.png`（11 张） | AC-03～AC-06 页面级截图 |
| `final-self-test-report.md` | 本报告 |
| `merge-risk-report.md` | B-6 跨分支合并风险上报（C 分支回退 D14/D16 与 aurora.ts 重新引入） |

## 3. 数据库变更

无。未修改 `database/schema.sql`、`database/seed.sql` 或任何表结构/列名/索引；全部业务基于既有 19 张表。

## 4. API 变更

无新增、无删除、无契约变更。M3/M4/M5 沿用既定 API-16～28、40～42、G-02～G-08；`/memory-graph` 前端路由为增量视图，未改后端。
仅向队长提交 `docs/api.md` 5.2 的 3 处文字修正建议（API-24 不刷新索引、API-26 `status` 允许 0～3、G-07 递归删子分类），不涉及代码。

## 5. 本地运行命令与环境变量

```
# 后端（18080）
cd backend && mvn spring-boot:run
# 前端（5173，Vite 代理 /api → localhost:18080）
cd frontend && npm install && npm run dev
# 前端构建校验
cd frontend && npm run build
```

环境变量沿用仓库 `.env.example` / `deploy/.env.example`（`JWT_SECRET`、`DB_PASSWORD`、`AI_PROVIDER=mock` 等），本次未新增变量、未提交任何真实密钥或口令。演示账号 `demo / Demo@123456`、`admin / Admin@123456`。

## 6. 自动化 / 手工测试结果

| 项目 | 结果 | 来源 |
| --- | --- | --- |
| 前端 `npm run build` | ✅ 通过（5.27s，仅既有 chunk >500kB 警告） | 本机本次复跑 |
| 后端 `mvn test` | ✅ 6/6 | 队长机（`docs/acceptance.md`） |
| `smoke_m3_m5.py` | ✅ 157/157 | 队长机 MySQL 8.0.44 + ngram |
| `smoke_m2_m8.py` / `smoke_link_sync.py` | ✅ 109/109、13/13 | 队长机 |
| 页面级 AC-03 / AC-04 / AC-05 / AC-06 | ✅ 通过（11 张截图） | 本机 Chromium + `demo` 账号；浏览 14→15、复制 6→7、临时 Markdown 条目已删 |
| D14 `MarkdownPreview` 白名单渲染 | ✅ 通过 | 临时条目实测 `<h2>/<strong>/<code>/<pre>/<ul>` 正常、`<script>` 转义未执行 |
| 板块切换性能 | ✅ p95 6ms，382 帧仅 1 帧 >50ms | 录屏帧间隔校验（SVG 静态化 + 纯 translate） |
| 索引一致性 | ✅ 13 个写入入口全覆盖 | `T3-3/index-sync-audit.md` |

## 7. 已知问题与风险

1. **本机 MariaDB 10.4 不支持 ngram**：中文全文检索与 API-28 相似推荐在本机走降级路径；正式验收以队长机 MySQL 8 + ngram 为准（已完成，157/157）。
2. **历史提交信息前缀**：本分支早期 18 个 `style(...)` 与 1 个 git 自动生成的 `Revert "..."` 不在 9.7 枚举 `feat|fix|docs|refactor|test` 内。这些提交已推送且被 `dev` 合并（`2590e10`），按「禁止强改历史」未重写；本次及后续新提交全部使用规范前缀。
3. **跨分支回退风险（2026-12-29 16:40 核对）**：C 分支 `0523b31` 因合并 `integration/stage3` 重新带回 `api/aurora.ts`、`MarkdownView.vue` 与旧版 `MemoryGraphView.vue`（D14/D16 与 K-2 受影响）；我的目录零引用 `aurora.ts`。已按 B-6 写成 3 张缺陷单上报（`merge-risk-report.md`），由队长 K-1/K-2 合并时取 B 分支版本并删旧文件，我未改动 C 分支。
4. **`docs/api.md` 5.2 三处文字口径**：见 `T3-3/api-5.2-diff.md`，建议队长在 K-3 文档定稿时修正，无需改后端或冒烟脚本。
5. **Aurora 深色主题对比度**：C 的四页需走 `variables.css` 语义变量，由队长 K-2 合并后复核。

## 8. 下一步

1. 队长按 K-1/K-2 合并 `feature/frontend-ai` 到 `dev`，按 `merge-risk-report.md` 取 B 分支的 `KnowledgeDetailView.vue` 与 `MemoryGraphView.vue`、删除 `MarkdownView.vue` 与 `api/aurora.ts`；按 K-3 采纳 5.2 三处修正、汇总 AC 留证。
2. 我按 B-6 在合并后 48 小时内值守缺陷单，仅修 `module/{knowledge,snippet,bug}`、`views/{knowledge,snippet,bug}` 与 `views/memory`；公共文件或他人目录问题报队长。
