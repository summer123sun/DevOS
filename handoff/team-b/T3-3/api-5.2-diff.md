# B-1：docs/api.md 5.2 与 8 项实现细节清单的差异核对

> 对照基准：`origin/dev:docs/api.md` §5.2「M3～M5 实现补充说明（2026-12-29 实测）」 vs `handoff/team-b/T3-3/api-5.1-implementation-details.md`（队友 B 实读后端代码所得）。
> 后端代码范围：`backend/src/main/java/com/devos/module/{knowledge,snippet,bug}/service/*.java`、`dto/*.java`（`origin/dev` 相对 `feature/knowledge-assets` 仅新增 Dockerfile / .dockerignore，业务代码完全一致）。
> 结论：**3 处差异**（2 处为 5.2 口径需修正、1 处为 5.2 描述不完整），其余口径一致。

## 差异 1（需修正）：API-24 复制是否刷新 memory_item 索引

| 项 | 内容 |
| --- | --- |
| 5.2 原文 | 「API-24 `POST /api/snippets/{id}/copy` 返回 `{code, content, copyCount}`……`copy_count+1` **并刷新索引**。」 |
| 代码实况 | `SnippetService.copy()`（194–203 行）只执行 `copy_count = copy_count + 1`、`selectById`、`CopyVO.of(saved.getCode(), saved.getCopyCount())`，**未调用 `refreshIndex` / `memoryIndexService.upsert`** |
| 判定 | 5.2 有误。索引文本 `search_text` 由 `title + language + description + code 前 2000` 组成，不含 `copy_count`，复制也不改这些字段，因此不刷新索引是正确设计 |
| 修正建议 | 将「并刷新索引」改为「**不刷新索引（复制仅递增 `copy_count`，索引文本不含该字段）**」 |
| 影响 | 不影响 157 项冒烟结果；只影响文档口径 |

## 差异 2（需修正）：API-26 登记 Bug 时 status 的取值范围

| 项 | 内容 |
| --- | --- |
| 5.2 原文 | 「API-26：`title(≤200)`、……、`status?(0 待处理/1 排查中，默认 0)`」 |
| 代码实况 | `BugSaveRequest.status` 标注 `@Min(0) @Max(3)`；`BugService.create()`（123–126 行）同样校验 `status < 0 \|\| status > 3 → 40001`，默认 `0`，允许登记时直接为 `0/1/2/3`；只有 G-04 更新接口做 `0→1→2→3` 单向相邻流转限制 |
| 判定 | 5.2 把「创建时可选值」误写成与更新流转相同的 `0/1` |
| 修正建议 | 改为「`status?(0 待处理/1 排查中/2 已解决/3 已关闭，默认 0，越界 40001；登记时不校验相邻流转，相邻流转限制仅作用于 G-04 更新)`」 |
| 影响 | 不影响 157 项冒烟结果；避免前端/自动化脚本按 0/1 误判 40001 |

## 差异 3（描述不完整）：G-07 删除分类是否递归删除子分类

| 项 | 内容 |
| --- | --- |
| 5.2 原文 | 「`DELETE /api/categories/{id}`：删除分类并把其下知识条目的 `category_id` 置空。」 |
| 代码实况 | `CategoryService.delete()`（130–149 行）BFS 收集目标分类及**全部后代分类 id**，先 `UPDATE knowledge_item SET category_id = NULL WHERE ... category_id IN (...)`，再 `DELETE FROM knowledge_category WHERE ... id IN (...)`，返回 `{id}` |
| 判定 | 5.2 未说明「递归删除全部子分类」，也未说明知识置空范围是「自身 + 所有子分类」 |
| 修正建议 | 改为「递归删除自身与全部子分类，并将这些分类下未删知识条目的 `category_id` 置 NULL，返回 `{id}`；跨用户/不存在 40301」 |
| 影响 | 不影响冒烟断言；涉及级联删除口径说明 |

## 核对一致口径（无差异，仅备注）

- **8 项维度**：入参校验 40001 / 归属统一 40301 / 状态与乐观锁 40901 / 分页默认 `page=1,size=10,≤100` / 排序白名单 / 索引 try-catch 仅 WARN 不阻塞 / `projectId=0` 清空、不传不改 / API-21 复用 `MemoryLinkService.create` 并双写 `knowledge_item.project_id` —— 均与 5.2 及 5.1 一致。
- **API-28**：5.2 写「基于标题/错误信息提取词项（CJK 二元组 + 英文数字词）用 ngram 全文检索召回，返回前 5 条」，与我清单一致；我清单另补了 `score = MATCH AGAINST(boolean) * (title LIKE 3 / keywords LIKE 2 / else 1)` 与排序 `score DESC, updated_at DESC`，可作为 5.2 的补充细节。
- **API-19 count**：5.2 指向 5.1，我清单明确「直接归属该分类且 `deleted=0` 的知识数（含草稿/已发布/归档，父节点不聚合，见 D4）」，与代码一致，建议保留作为 5.1 引用说明。
- **API-27 已关闭判定**：代码为 `status >= 3`（状态上限 3，等价于 5.2 的「已关闭（3）」）。

> 队长如采纳上述修正，只需改 `docs/api.md` 5.2 三处文字，无需改后端代码或冒烟脚本。
