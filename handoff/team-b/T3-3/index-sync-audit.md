# B-5：memory_item 索引一致性自查确认清单

> 核对范围：`backend/src/main/java/com/devos/module/{knowledge,snippet,bug}/service/*.java` 全部写入型 public 方法；对照 `MemoryIndexService.upsert/delete` 调用、`docs/api.md` 5.2 与队长 `smoke_m3_m5.py` 157/157 冒烟结果。
> 统一口径：索引写入在 Service 内 try-catch，仅 WARN 日志、不阻塞业务主流程；`obj_type` 知识=2、代码=3、Bug=4；删除均同时清理 `memory_link` 中 src/dst 指向该对象的关联。

## 一、写入操作逐项确认表

| 模块 | 操作（接口） | 索引动作 | 代码位置 | 关联清理 | 结论 |
| --- | --- | --- | --- | --- | --- |
| 知识 | 新建 API-17 `POST /api/knowledge` | `refreshIndex(saved)` → `upsert(uid, 2, id, ...)` | `KnowledgeService.create()` L167 / `refreshIndex()` L427–436 | 写 `knowledge_tag` | ✅ 同步 |
| 知识 | 修改 API-18 `PUT /api/knowledge/{id}` | `refreshIndex(saved)` → `upsert(uid, 2, id, ...)` | `KnowledgeService.update()` L228 | 条件更新 + `replaceTags` | ✅ 同步 |
| 知识 | 标签替换 API-20 `POST /api/knowledge/{id}/tags` | 不刷新索引（索引文本不含 tag 字段） | `KnowledgeService.setTags()` L255 | 重建 `knowledge_tag` | ✅ 符合设计 |
| 知识 | 建立关联 API-21 `POST /api/knowledge/{id}/link` | 不刷新索引（索引文本不含关联/项目字段） | `KnowledgeService.link()` L263 → `MemoryLinkService.create` | 写 `memory_link` + 双写 `project_id` | ✅ 符合设计 |
| 知识 | 删除 G-02 `DELETE /api/knowledge/{id}` | `memoryIndexService.delete(uid, 2, id)` | `KnowledgeService.delete()` L276–296（L290） | 清 `knowledge_tag`；清 `memory_link` 中 `src_type=2 AND src_id=?` 或 `dst_type=2 AND dst_id=?` | ✅ 同步 |
| 代码 | 新建 API-23 `POST /api/snippets` | `refreshIndex(saved)` → `upsert(uid, 3, id, ...)` | `SnippetService.create()` L128 / `refreshIndex()` L319–328 | 写 `snippet_tag` | ✅ 同步 |
| 代码 | 修改 G-03 `PUT /api/snippets/{id}` | `refreshIndex(saved)` → `upsert(uid, 3, id, ...)` | `SnippetService.update()` L176 | 条件更新 + `replaceTags` | ✅ 同步 |
| 代码 | 复制 API-24 `POST /api/snippets/{id}/copy` | **不刷新索引**（仅 `copy_count+1`，索引文本不含复制次数） | `SnippetService.copy()` L194–203 | 无关联变更 | ✅ 代码正确；⚠️ 与 5.2「并刷新索引」文字不符，详见 `api-5.2-diff.md` 差异 1 |
| 代码 | 删除 G-03 `DELETE /api/snippets/{id}` | `memoryIndexService.delete(uid, 3, id)` | `SnippetService.delete()` L207–227（L221） | 清 `snippet_tag`；清 `memory_link` 中 `src_type=3`/`dst_type=3` | ✅ 同步 |
| Bug | 新建 API-26 `POST /api/bugs` | `refreshIndex(saved, null)` → `upsert(uid, 4, id, ...)` | `BugService.create()` L148 | 无 | ✅ 同步 |
| Bug | 提交方案 API-27 `POST /api/bugs/{id}/solution` | `refreshIndex(saved, solution)` → `upsert(uid, 4, id, ...)`（索引含 cause/solution） | `BugService.submitSolution()` L192 | 1:1 upsert `bug_solution` | ✅ 同步 |
| Bug | 修改 G-04 `PUT /api/bugs/{id}` | `refreshIndex(saved, solution)` → `upsert(uid, 4, id, ...)`（先重读 `bug_solution` 拼入索引） | `BugService.update()` L286–289 | 无 | ✅ 同步 |
| Bug | 删除 G-04 `DELETE /api/bugs/{id}` | `memoryIndexService.delete(uid, 4, id)` | `BugService.delete()` L295–317（L311） | 删 `bug_solution`；清 `memory_link` 中 `src_type=4`/`dst_type=4` | ✅ 同步 |

## 二、索引文本口径确认（与 M6 `rebuild*` 一致）

| obj_type | title | summary | keywords | search_text |
| --- | --- | --- | --- | --- |
| 2 知识 | `title` 截 200 | `summary` 截 300 | `keywords` 截 255 | `title + keywords + summary + content 前 2000`，截 8000 |
| 3 代码 | `title` 截 200 | `description` 截 300 | `language` 截 255 | `title + language + description + code 前 2000`，截 6000 |
| 4 Bug | `title` 截 200 | `errorMessage`（空则 title）截 300 | `environment` 截 255 | `title + environment + errorMessage 前 1500 + reproduceStep 前 800 + cause 前 800 + solution 前 800`，截 8000 |

## 三、自查结论

1. **知识 / 代码 / Bug 的新建、修改、删除、提交方案（API-27）共 13 个写入入口，凡影响索引文本的操作均已调用 `upsert` 或 `delete`，无遗漏。**
2. 3 个「不刷新索引」入口（API-20 标签替换、API-21 关联建立、API-24 复制）均不改变索引文本字段，属于预期行为；其中 API-24 与 `docs/api.md` 5.2 文字有出入，已提交修正建议（`api-5.2-diff.md`）。
3. 所有删除均同步清理 `memory_link`，API-21 复用 M6 `MemoryLinkService.create` 并双写 `knowledge_item.project_id`；与队长 `smoke_m3_m5.py` 157/157、`smoke_link_sync.py` 13/13 结果一致。
4. 索引异常被 try-catch 吞掉仅记 WARN，不影响业务写入成功；检索侧按 `user_id` 隔离，草稿不可检索、归档默认不可见（`includeArchived=true` 可见）。

**确认人：队友 B（M3/M4/M5 负责人）——索引一致性自查通过，无待修缺陷。**
