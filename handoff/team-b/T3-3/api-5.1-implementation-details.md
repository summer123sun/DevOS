# 补发 T3-3：阶段 1「8 项实现细节清单」（M3/M4/M5 全接口）

> 来源：队友 B 实读当前 `feature/knowledge-assets` 后端代码（KnowledgeService / CategoryService / TagService / SnippetService / BugService / *Controller / *DTO / `BugSimilarMapper.xml` / `database/schema.sql`），并与 `origin/dev` 的 `docs/api.md` 5.2 节（157 项冒烟实测口径）逐一核对。
> 用途：队长补进 `D:/summer/JAVAcode/DevOs/docs/api.md` 5.1。**无新增接口、无字段/错误码契约变更**。
> 与 5.2 的两处口径修正（以代码为准）：① API-24 复制只 `copy_count+1`，**不刷新 `memory_item` 索引**；② API-26 登记时 `status` 允许 0～3（默认 0），不同于更新时的单向相邻流转。

## 一、8 项实现细节总览（跨模块口径）

| 维度 | 统一实现口径 |
| --- | --- |
| ① 入参校验 | DTO 用 `@Valid`（`@NotBlank/@NotNull/@Size/@Min/@Max/@Pattern`）→ 40001；业务校验在 Service 层：标题长度/非空、代码长度、语言受控词表、排序白名单、引用资源归属；归属校验统一 `UserContext.requireUserId()` + `id + user_id` 条件，查不到抛 `BizException(ErrorCode.FORBIDDEN)`（40301），不做「先查再比对」 |
| ② 返回口径 | 统一 `Result{code,message,data,traceId,timestamp}`（HTTP 200 + code 表达业务错误）；分页 `PageResult{records,total,page,size}`；ID 由 `@JsonSerialize(ToStringSerializer)` 输出字符串；时间 `yyyy-MM-dd HH:mm:ss`；DTO camelCase；列表 VO 均不含大正文（知识不含 `content`、代码不含 `code`、Bug 不含 `reproduce_step`/方案正文） |
| ③ 状态流转 | 知识 `status` 0 草稿/1 已发布/2 已归档，创建默认 1（Bug 转化 `sourceType=3` 默认 0），更新可任意 0/1/2 切换；Bug `status` 0 待处理→1 排查中→2 已解决→3 已关闭，仅允许单向相邻流转（G-04 更新），跳级/回退 40901；API-27 提交方案直接置 2 并写 `resolved_at`（已关闭 `status>=3` 再提交 40901） |
| ④ 错误码 | 40001 参数校验（空/超长/非法枚举/非法排序/超三层/父分类成环/颜色格式错）；40101 未登录或过期；40301 不存在或无权（含跨用户与引用他人分类/项目/标签/Bug）；40901 乐观锁过期、同父级分类重名、标签重名、重复关联、Bug 非法状态流转、已关闭 Bug 提交方案 |
| ⑤ 排序分页默认值 | 三个列表接口均 `page` 默认 1（`Math.max(1,page)`）、`size` 默认 10、上限 100（`Math.min(100,Math.max(1,size))`）；所有排序末尾追加 `orderByDesc(id)` 保证稳定；非法 `sort` → 40001；分类树/标签库不分页 |
| ⑥ 索引写入时机 | 保存/更新/删后同步 `MemoryIndexService.upsert/delete`，`try-catch` 打 WARN 日志不阻塞主流程；常量：知识 `OBJ_KNOWLEDGE=2`、代码 `OBJ_SNIPPET=3`、Bug `OBJ_BUG=4`。知识 create/update/delete；代码 create/update/delete（**copy 不写索引**）；Bug create/update/submitSolution/delete |
| ⑦ 关联与 project_id 处理 | `projectId=0` 或 `null` 在 create 视为不关联，在 update 传 `0` 表示清空（`project_id = NULL`），不传表示不改；引用项目须 `user_id + deleted=0` 否则 40301；API-21 复用 M6 `MemoryLinkService.create`，`srcType=2` 固定，知识↔项目双写 `knowledge_item.project_id`（见 `docs/api.md` 5.1）；API-40 `projects[]` 由 `project_id` + `memory_link` 双向合并去重并校验项目可见性；删除知识/代码/Bug 均清理 `memory_link` 中 src/dst 指向该对象的关联 |
| ⑧ 用到的表字段 | `knowledge_item`、`knowledge_category`、`tag`、`knowledge_tag`、`code_snippet`、`snippet_tag`、`bug_record`、`bug_solution`、`memory_item`、`memory_link`、`project`（只读 name/id/user_id/deleted）。各表字段明细见第三节 |

## 二、逐接口明细（可直接粘贴 5.1）

### M3 技术知识库（API-16～18、19、20、21、40，G-02、G-07、G-08）

- **API-16 `GET /api/knowledge`**
  - 入参：`page=1`、`size=10`（上限 100）、`categoryId/tagId/projectId/status`（可选等值）、`keyword`（可选，覆盖 `title/summary/content` LIKE）、`sort`（白名单 `""`/`updatedAt,desc` 默认、`createdAt,desc`、`title,asc`、`viewCount,desc`，其余 40001）。
  - 返回：`PageResult<KnowledgeVO>`；列表项含 `categoryId/categoryName/projectId/projectName/tags[]`（id/name/color）、`status/sourceType/sourceId/viewCount/keywords/version/createdAt/updatedAt`，**不含 content**；`tagId` 走 `knowledge_tag` 子查询；`projectId` 只认 `knowledge_item.project_id`。
  - 表字段：`knowledge_item(id,user_id,category_id,project_id,title,summary,content,status,source_type,source_id,view_count,keywords,version,created_at,updated_at,deleted)`、`knowledge_category(id,name,user_id)`、`project(id,name,user_id,deleted)`、`knowledge_tag(knowledge_id,tag_id)`、`tag(id,name,color,user_id)`。
- **API-17 `POST /api/knowledge`**
  - 入参：`title` 必填 trim 后非空 ≤120；`content` 必填非空白；`summary` 自动截取 `content` 前 300 字，`keywords` 截 255 字并 trimToNull；`status` 0/1/2（默认 1，`sourceType=3` 默认 0）；`sourceType` 仅 1 手工 / 3 Bug 转化（2=AI 保存须走 `/api/ai/save`，否则 40001）；`sourceType=3` 时 `sourceId` 必填且须本人未删 Bug，否则 40001/40301；`categoryId/projectId` 可选，非本人或不存在 40301；`tagIds` 去重、须全为本人标签，否则 40301（不自动建标签）。
  - 返回：`KnowledgeVO`（含补齐的 `categoryName/projectName/tags[]`）；初始 `viewCount=0,version=0,deleted=0`。
  - 索引：`insert` → `replaceTags` → `refreshIndex(upsert obj_type=2)`。`search_text` = title + keywords + summary + content 前 2000 字，截 8000；`title` 截 200、`summary` 截 300、`keywords` 截 255。
  - 表字段：`knowledge_item` 全字段、`knowledge_tag`、`tag`、`knowledge_category`、`project`、`bug_record(id,user_id,deleted)`、`memory_item(user_id,obj_type,obj_id,title,summary,keywords,search_text)`。
- **API-18 `PUT /api/knowledge/{id}`**
  - 入参：`version` 必传，`@NotNull`；`title` ≤120；`content` 传则非空白并重算 `summary`；`status` 0/1/2（`@Min/@Max`，可任意切换）；`categoryId`/`projectId` 传 `0` 置 NULL、不传不改、非 0 校验归属；`keywords` 空串置 NULL；`tagIds` 不传不改、`[]` 清空、非本人 40301。
  - 状态/错误：条件更新带 `id + user_id + version`，影响行数 0 → 40901「内容已被修改，请刷新后重试」；成功后 `version+1`。
  - 索引：更新成功后 `refreshIndex(upsert obj_type=2)`。
  - 表字段：`knowledge_item` 全字段、`knowledge_tag`、`tag`、`knowledge_category`、`project`、`memory_item`。
- **API-40 `GET /api/knowledge/{id}`**
  - 入参：路径 `id`；Service 层 `requireOwned(id)`（`id + user_id`，不存在/跨用户 40301，未登录 40101）。
  - 返回：`KnowledgeDetailVO{id,title,content,summary,category{id,name},tags[]{id,name,color},projects[]{id,name},status,sourceType,sourceId,viewCount,keywords,version,createdAt,updatedAt}`。
  - 副作用：每次浏览 `UPDATE knowledge_item SET view_count = view_count + 1 ...` 且本次响应返回累加后的 `viewCount`；`projects[]` = `memory_link` 双向项目关联 ∪ `project_id`，再以 `user_id + deleted=0` 过滤项目可见性。
  - 表字段：`knowledge_item`、`knowledge_category(id,name,user_id)`、`knowledge_tag`、`tag`、`memory_link(user_id,src_type,src_id,dst_type,dst_id)`、`project(id,name,user_id,deleted)`。
- **API-19 `GET /api/categories`**：仅本人分类，按 `sort_no ASC, id ASC` 组装树（最多三层）；节点 `{id,parentId,name,sortNo,count,createdAt,updatedAt,children[]}`；`count` = 直接归属该分类且 `deleted=0` 的知识数（含草稿/已发布/归档，父节点不聚合，见 D4）。
- **API-20 `POST /api/knowledge/{id}/tags`**：body `{tagIds:[]}` 必传（`@NotNull`，空数组清空）；先 `requireOwned` 再 `DELETE FROM knowledge_tag` 后逐条插入，**全量替换、不自动创建标签**；标签非本人 40301；返回替换后 `TagVO[]`（按 `t.id` 升序）；不改 `memory_item` 索引。
- **API-21 `POST /api/knowledge/{id}/link`**：body `{dstType(1 项目/2 知识/3 代码/4 Bug), dstId, relation?(belong|related|solve|cite，默认 related)}`；`srcType=2`、`srcId=id` 固定；`requireOwned(id)` 后复用 M6 `MemoryLinkService.create(LinkCreateRequest)` → 自带归属校验 40301、同方向同关系重复 40901、非法 relation 40001、写 `project_event` 与刷新 `project.last_active_at`；知识↔项目双写 `knowledge_item.project_id`（见 5.1）；返回 M6 `LinkVO`。
- **G-02 `DELETE /api/knowledge/{id}`**：软删 `deleted=1`（`id + user_id + deleted=0`）；清 `knowledge_tag`；清 `memory_link` 中 `src_type=2 AND src_id=?` 或 `dst_type=2 AND dst_id=?`；`memoryIndexService.delete(user_id, 2, id)`（异常仅 WARN）；返回 `{id:字符串}`；删除后详情/更新/删除再访问 40301。
- **G-07 分类维护**：`POST /api/categories` `{name(≤50 必填), parentId?(0=顶级), sortNo?(默认0)}`，`parentId` 深度 ≥3 → 40001，同父级重名（唯一索引 `uk_knowledge_category_parent_name`）→ 40901，父级属他人 → 40301；`PUT /api/categories/{id}` 不传字段不改，`parentId=0` 移顶级，父为自身/后代或移动后超三层 → 40001，重名 40901；`DELETE /api/categories/{id}` 递归删除自身与全部子分类，并把这些分类下 `knowledge_item.category_id` 置 NULL，返回 `{id}`。
- **G-08 标签库**：`GET /api/tags` 仅本人、按 `created_at DESC, id ASC`；`POST /api/tags` `{name(≤30 必填), color?(^#[0-9a-fA-F]{6}$，默认 #2B5797)}`，同名 40901、颜色格式错 40001；`DELETE /api/tags/{id}` 显式删除 `knowledge_tag`、`snippet_tag` 关联后删 `tag`，**不删知识/代码正文**，跨用户 40301。

### M4 代码资产库（API-22～24、42，G-03）

- **API-22 `GET /api/snippets`**：`page=1/size=10(≤100)`；筛选 `language`（须在受控词表，否则 40001）、`tagId`（`snippet_tag` 子查询）、`keyword`（覆盖 `title/description/code`，取交集）；`sort` 白名单 `""`/`updatedAt,desc` 默认、`createdAt,desc`、`title,asc`、`copyCount,desc`，其余 40001；列表项含 `categoryName` 无（为 `projectName/tags[]/copyCount/language/version` 等），**不含 `code`**。
- **API-23 `POST /api/snippets`**：`title` 必填 ≤150；`code` 必填非空白且 ≤200000 字符；`language` 默认 `text`，仅 `java|sql|js|ts|vue|shell|text`（大小写归一小写）否则 40001；`description` ≤500 且 trimToNull；`projectId` 归属校验 40301；`tagIds` 去重且本人 40301；初始 `copyCount=0,version=0,deleted=0`；写 `snippet_tag` 后 `refreshIndex(upsert obj_type=3)`。
- **API-42 `GET /api/snippets/{id}`**：`id + user_id` 归属校验（40301）；返回 `SnippetDetailVO`（含完整 `code`、`copyCount`、`version`、`projectName`、`tags[]`），**不累加 copyCount**。
- **API-24 `POST /api/snippets/{id}/copy`**：`requireOwned` 后 `copy_count = copy_count + 1`；返回 `CopyVO{code, content, copyCount}`（`code` 与 `content` 同为正文，兼容文档字面，前端建议用 `content`）；**不刷新索引**。
- **G-03 `PUT /api/snippets/{id}`**：`version` 必传，条件更新 `id+user_id+version`，影响 0 行 40901；`title/code/language/description` 可选校验同 API-23；`description` 空串置 NULL；`projectId=0` 清空、非 0 校验归属；`tagIds` 不传不改、`[]` 清空；成功 `version+1` 并 `refreshIndex`。
- **G-03 `DELETE /api/snippets/{id}`**：软删 `deleted=1`；清 `snippet_tag`；清 `memory_link` 中 `src_type=3` 或 `dst_type=3` 关联；`memoryIndexService.delete(user_id,3,id)`（异常仅 WARN）；返回 `{id}`。
- 表字段：`code_snippet(id,user_id,project_id,title,language,code,description,copy_count,version,created_at,updated_at,deleted)`、`snippet_tag(snippet_id,tag_id)`、`tag`、`project`、`memory_item`、`memory_link`。

### M5 Bug 经验实验室（API-25～28、41，G-04）

- **API-25 `GET /api/bugs`**：`page=1/size=10(≤100)`；筛选 `projectId`、`status`（0～3，越界 40001）、`keyword`（覆盖 `title/environment/error_message`）；`sort` 白名单 `""`/`happenedAt,desc` 默认、`createdAt,desc`、`updatedAt,desc`、`title,asc`，其余 40001；列表 `BugVO` 含 `projectName/hasSolution/status/happenedAt/resolvedAt/version`，**不含复现步骤与方案正文**。
- **API-26 `POST /api/bugs`**：`title` 必填 ≤200；`environment` ≤200；`errorMessage/reproduceStep` 可选（缺复现步骤仅 `log.info` 温和提示，允许保存）；`status` 0～3（默认 0，越界 40001）；`projectId` 归属校验 40301；`happenedAt` 缺省 `LocalDateTime.now()`；初始 `version=0,deleted=0`；返回 `BugVO{hasSolution=false}`；写 `refreshIndex(saved,null)`。
- **API-41 `GET /api/bugs/{id}`**：`id + user_id` 归属校验（40301）；`BugDetailVO` 含四段（现象/环境/错误信息/复现步骤）、`projectName`、`status`、`resolvedAt`、`version`，`solution` 未提交时为 `null`（否则 `BugSolutionVO{cause,solution,refUrl,verified,createdAt,updatedAt}`）。
- **API-27 `POST /api/bugs/{id}/solution`**：`requireOwned`；`status>=3` 已关闭 → 40901；`cause/solution` 可选、trimToNull，`refUrl` ≤255，`verified` 非 0 即 1（默认 0）；按 `bug_id + user_id` 1:1 upsert `bug_solution`；随后 `bug_record.status=2` 且 `resolved_at` 为 null 时写当前时间；`refreshIndex(saved, solution)`；返回 `BugVO`（`hasSolution=true,status=2`）。
- **API-28 `GET /api/bugs/{id}/similar`**：`requireOwned`；从当前 Bug 的 `title + error_message` 提取词项（CJK 二元组 + 英文数字词 ≥2，最多 24 项，空格 OR 拼接）；查 `memory_item(obj_type=4)` 全文检索 JOIN `bug_record(user_id + deleted=0)`、排除自身、`LIMIT 5`；`score = MATCH AGAINST(boolean) * (title LIKE 3 / keywords LIKE 2 / else 1)`，按 `score DESC, updated_at DESC`；返回 `SimilarBugVO[]{id,title,environment,errorMessage,status,route("/bugs/{id}"),score,updatedAt}`；无词项或检索异常降级返回 `[]`。
- **G-04 `PUT /api/bugs/{id}`**：`version` 必传；状态仅允许单向相邻 `0→1→2→3`，跳级/回退 40901，`status=2` 且 `resolved_at` 为空时写当前时间；`title` ≤200、`environment` ≤200、`errorMessage/reproduceStep/happenedAt` 可选；`projectId=0` 清空、非 0 校验归属；条件更新 `id+user_id+version` 影响 0 行 40901，成功 `version+1` 并 `refreshIndex(saved, solution)`。
- **G-04 `DELETE /api/bugs/{id}`**：软删 `deleted=1`；删 `bug_solution`；清 `memory_link` 中 `src_type=4` 或 `dst_type=4` 关联；`memoryIndexService.delete(user_id,4,id)`（异常仅 WARN）；返回 `{id}`。
- 表字段：`bug_record(id,user_id,project_id,title,environment,error_message,reproduce_step,status,happened_at,resolved_at,version,created_at,updated_at,deleted)`、`bug_solution(id,bug_id,user_id,cause,solution,ref_url,verified,created_at,updated_at)`、`memory_item`、`memory_link`、`project`。

## 三、索引文本拼接对照（与 M6 rebuild 一致）

| 对象 | obj_type | title | summary | keywords | search_text |
| --- | --- | --- | --- | --- | --- |
| 知识 | 2 | title 截 200 | summary 截 300 | keywords 截 255 | title + keywords + summary + content 前 2000，截 8000 |
| 代码 | 3 | title 截 200 | description 截 300 | language 截 255 | title + language + description + code 前 2000，截 6000 |
| Bug | 4 | title 截 200 | errorMessage（空则 title）截 300 | environment 截 255 | title + environment + errorMessage 前 1500 + reproduceStep 前 800 + cause 前 800 + solution 前 800，截 8000 |

> 索引在事务提交前调用但内部 try-catch 吞异常，仅 WARN 日志，保证业务写入不被检索不可用阻塞；删除时调用 `memoryIndexService.delete` 同理。
