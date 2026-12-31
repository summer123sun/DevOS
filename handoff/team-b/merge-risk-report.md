# B-6 缺陷值守：跨分支合并风险上报（给队长）

> 发现时间：2026-12-29 16:40；上报人：队友 B。
> 核对基准：本地 `feature/knowledge-assets` HEAD `8cc60b2` vs 远端 `origin/feature/frontend-ai` HEAD `0523b31`、`origin/dev` HEAD `3a8d131`。
> 边界：以下回退位于队友 C 分支（`a293da8 feat(frontend): 合并 integration/stage3` 引入），按 D15 / B-6「公共文件与他人目录的问题一律报队长」，我未改动 C 分支或公共文件。

## 缺陷单 1（按 §9.6 格式）

`[前端/知识模块][严重] C 分支合并 integration/stage3 后回退 D14 的 MarkdownPreview 替换并带回旧 MarkdownView.vue - 复现：git diff HEAD origin/feature/frontend-ai -- frontend/src/views/knowledge/KnowledgeDetailView.vue frontend/src/views/knowledge/MarkdownView.vue - 期望：按 D14 仅保留 components/MarkdownPreview.vue（props source: string），仓库内无重复 Markdown 渲染组件（B-2 验收项） - 实际：C 分支 KnowledgeDetailView.vue 第 56/171 行仍调用 ./MarkdownView.vue，且 MarkdownView.vue 重新存在 - 证据：C 分支 `git show origin/feature/frontend-ai:frontend/src/views/knowledge/KnowledgeDetailView.vue | grep Markdown` 输出 `<MarkdownView v-if="detail.content" :source="detail.content" />` 与 `import MarkdownView from './MarkdownView.vue'`；B 分支 `8cc60b2` 对应为 `<MarkdownPreview ... />` 与 `import MarkdownPreview from '@/components/MarkdownPreview.vue'`，且 B 分支已 `git rm` 旧文件（提交 `31ae989`）。`

**建议处理（K-1 合并时）**：`views/knowledge/KnowledgeDetailView.vue` 取 B 分支版本（仅 2 行差异），并删除 `views/knowledge/MarkdownView.vue`；其余知识页两分支一致。

## 缺陷单 2

`[前端/记忆图谱][一般] C 分支带回旧版 MemoryGraphView.vue，D16 视觉与 SMIL 动态核心丢失 - 复现：git diff --stat HEAD origin/feature/frontend-ai -- frontend/src/views/memory/MemoryGraphView.vue - 期望：按 D16 保留 B 的 /memory-graph 页面与 MemoryGraphView.vue 视觉改动（中心发光核心 + 环绕节点 + SMIL animateTransform ±8px/3.4s 浮动） - 实际：C 分支该文件与 B 分支相差 108+/244- 行，animateTransform 出现 0 次（B 分支 5 次），为 9c0933a 之前的旧版 - 证据：git diff 统计与 grep 计数。`

**建议处理（K-1 合并时）**：`frontend/src/views/memory/MemoryGraphView.vue` 取 B 分支（`feature/knowledge-assets` HEAD）版本；路由仍由队长维护。

## 缺陷单 3

`[前端/API 清理][建议] C 分支重新带回 frontend/src/api/aurora.ts - 复现：git ls-tree -r --name-only origin/feature/frontend-ai -- frontend/src/api/aurora.ts - 期望：按 D13 / K-2 合并后删除 api/aurora.ts 且无引用 - 实际：文件重新存在（内容与 B 分支一致），但 C 分支全量 grep 'api/aurora' 零引用，我的文件亦零引用 - 证据：git grep -n 'api/aurora' origin/feature/frontend-ai -- frontend/src 输出为空。`

**建议处理（K-2）**：合并后直接 `git rm frontend/src/api/aurora.ts`，无引用阻塞；不会造成类型冲突。

## 影响与结论

- 三处均为**合并选取问题**，我的分支内容与 B-1～B-8 交付口径一致、无需改动。
- 若 K-1 直接以 C 分支为底合入而未处理上述 3 个文件，会同时破坏 D14（重复渲染组件）、D16（记忆图谱视觉改动丢失）并让 K-2 的清理多出一步。
- 其余我的目录（`views/{knowledge,snippet,bug}` 除 KnowledgeDetailView 外、`api/{knowledge,snippet,bug}.ts`、`views/memory` 除上述回退）与 C 分支无差异，可自动合并。
