# M3/M4/M5 接口冒烟用例表（队友 B → 队长合并转自动化脚本）

> 对应 T3-3 第 3 项；覆盖 API-16～28、40～42、G-02～G-04、G-07、G-08 共 27 个端点。
> 约定：① HTTP 恒为 200，业务码看响应体顶层 `code`（成功 `0`）；② 除注明外均带 `Authorization: Bearer <A_token>`；③ 所有端点**未登录/过期 token → 40101**（表中省略不重复）；④ A/B 为两个独立注册账号，资源 ID 全为雪花 ID 字符串；⑤ 「不存在」与「跨用户」因 Service 统一 `id + user_id` 查询，均返回 `40301`；⑥ 预期响应码列写业务 `code`，括号为关键断言。

## 通用场景模板（每个带 `{id}` 的端点都要跑）

| 场景 | 构造方式 | 预期 code |
| --- | --- | --- |
| 未登录 | 不带 Authorization | 40101 |
| 跨用户 | 用 B token 访问 A 创建的资源 id | 40301 |
| 不存在/已删 | 传不存在的雪花 id 或已软删 id | 40301 |
| 参数错 | 缺必填/超长/非法枚举/非法 sort | 40001 |
| 状态或权限异常 | 乐观锁过期、非法流转、重复关联、重名、越层、已关闭再提交 | 40901 / 40001（按端点） |

---

## M3 知识库

### API-16 `GET /api/knowledge`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `?page=1&size=10`；再分别加 `categoryId/tagId/projectId/status/keyword`、`sort=createdAt,desc|title,asc|viewCount,desc` | 0；`records` 仅 A 数据，分页切片正确，列表项不含 `content`，含 `categoryName/projectName/tags[]` |
| 跨用户 | B token 加 `categoryId=A的分类` / `projectId=A的项目` / `tagId=A的标签` | 0；结果为空列表（`total=0`），不泄露 A 数据 |
| 不存在 | 传随机 `categoryId/projectId/tagId=999999999` | 0；空列表 |
| 参数错 | `sort=unknown,asc`、`status=9`、`size=0`、`size=999` | 非法 sort/status → 40001；`size` 被 clamp 到 1/100 返回 0 |
| 状态/权限异常 | 关键词含 SQL 片段或中文词 | 0；按 LIKE 字面匹配，无注入 |

### API-17 `POST /api/knowledge`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `{title,content,categoryId,projectId,keywords,tagIds}` | 0；`status=1,sourceType=1,viewCount=0,version=0`，`summary`=正文前 300 字，`memory_item(obj_type=2)` 已写入 |
| 跨用户 | `categoryId/projectId/tagIds` 任一为 A 之外用户资源；或 `sourceType=3,sourceId=B的Bug` | 40301 |
| 不存在 | `sourceType=3,sourceId=不存在BugId` 或任一引用 id 不存在 | 40301（sourceId 缺失则 40001） |
| 参数错 | 空标题/空正文/标题 121 字/`status=3`/`sourceType=2`/`sourceType=3` 缺 `sourceId` | 40001（来源类型 2 报「请使用 /api/ai/save」） |
| 状态/权限异常 | `sourceType=3` 不传 status | 0；默认 `status=0`（草稿），全局检索不可见 |

### API-40 `GET /api/knowledge/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | 访问 A 的知识详情（连续 2 次） | 0；含 `content/category/tags/projects`，`viewCount` 每次 +1 |
| 跨用户 | B token 访问 A 的 `{id}` | 40301 |
| 不存在 | 随机 id / 已 G-02 删除的 id | 40301 |
| 参数错 | `{id}=abc`（非数字） | 40001（参数绑定失败） |
| 状态/权限异常 | 知识 `status=0/2` 由本人访问 | 0；详情可读，但索引检索口径按 AC-06 限制 |

### API-18 `PUT /api/knowledge/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `{version:当前值, title, content, status:2, categoryId:0, projectId:0, tagIds:[]}` | 0；`version+1`、分类/项目清空、标签清空、`summary` 重算、索引刷新 |
| 跨用户 | B token 改 A 的知识 | 40301 |
| 不存在 | 随机 id / 已删除 id | 40301 |
| 参数错 | 缺 `version`、标题 121 字、`status=-1/3`、`content=""`、引用 B 的分类/项目/标签 | 缺 version/超长/状态越界/空正文 → 40001；引用他人 → 40301 |
| 状态/权限异常 | `version` 传过期值（并发修改） | 40901「内容已被修改，请刷新后重试」 |

### G-02 `DELETE /api/knowledge/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | 删除 A 的知识 | 0；`data.id` 为字符串；`deleted=1`，`knowledge_tag`/`memory_link`/`memory_item` 清理，项目 `knowledgeCount` 回落 |
| 跨用户 | B token 删 A 的知识 | 40301 |
| 不存在 | 随机 id / 重复删除 | 40301 |
| 参数错 | `{id}=abc` | 40001 |
| 状态/权限异常 | 删除后再次 GET 详情 | 40301 |

### API-20 `POST /api/knowledge/{id}/tags`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `{tagIds:[A标签1,A标签2]}`；再 `{tagIds:[]}` 清空 | 0；返回替换后 `TagVO[]` 按 id 升序，空数组清空；正文不变 |
| 跨用户 | B token 操作 A 的知识；或 body 含 B 的标签 id | 40301 |
| 不存在 | 随机知识 id / 随机标签 id | 40301 |
| 参数错 | 缺 `tagIds` 字段 | 40001 |
| 状态/权限异常 | 传重复 tagId | 0；内部去重后写入，不报唯一键冲突 |

### API-21 `POST /api/knowledge/{id}/link`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `{dstType:1,dstId:A项目,relation:"belong"}` | 0；写 `memory_link(src_type=2,src_id=知识,dst_type=1)` 且双写 `knowledge_item.project_id`，项目 `knowledgeCount` +1 |
| 跨用户 | B token 操作 A 的知识；或 `dstId` 为 B 的项目/代码/Bug | 40301 |
| 不存在 | 随机 `{id}` 或随机 `dstId` | 40301 |
| 参数错 | 缺 `dstType`/`dstId`、`dstType=0/5`、非法 `relation` | 40001 |
| 状态/权限异常 | 同方向同关系重复提交；解除关联后重连 | 重复 40901；解除后再连 0 |

### API-19 `GET /api/categories`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | A token 查询 | 0；仅 A 分类，三层树正确，节点 `count` 只统计直接归属且 `deleted=0`（父不聚合子） |
| 跨用户 | B token 查询 | 0；不含 A 分类 |
| 不存在 | —（无 id 入参） | — |
| 参数错 | 非法/缺失 token | 40101 |
| 状态/权限异常 | A 删除知识后复查分类树 | 0；对应节点 `count` 回落 |

### G-07 `POST /api/categories`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `{name:"前端",parentId:0}`；在其下建二级、三级 | 0；树深度 ≤3，`sortNo` 默认 0 |
| 跨用户 | `parentId` 指向 B 的分类 | 40301 |
| 不存在 | `parentId=随机不存在id` | 40301 |
| 参数错 | 空名称、名称 51 字、`parentId` 位于第三层（建第四层） | 40001 |
| 状态/权限异常 | 同父级重名 | 40901 |

### G-07 `PUT /api/categories/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | 改名/改 `sortNo`/`parentId=0` 移到顶级 | 0；不传字段保持原值 |
| 跨用户 | B token 改 A 的分类 | 40301 |
| 不存在 | 随机 id | 40301 |
| 参数错 | 名称 51 字、`parentId=自身`、`parentId=自身后代`、移动后超三层 | 40001 |
| 状态/权限异常 | 同父级重名 | 40901 |

### G-07 `DELETE /api/categories/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | 删除含子分类的父分类 | 0；自身与子分类全删，其下知识 `category_id=NULL` 且正文保留 |
| 跨用户 | B token 删 A 的分类 | 40301 |
| 不存在 | 随机 id / 重复删除 | 40301 |
| 参数错 | `{id}=abc` | 40001 |
| 状态/权限异常 | 删除后 GET 分类树 | 0；节点不再出现 |

### G-08 `GET /api/tags`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | A token 查询 | 0；仅 A 标签，按 `created_at DESC, id ASC` |
| 跨用户 | B token 查询 | 0；不含 A 标签 |
| 不存在 | — | — |
| 参数错 | 缺失 token | 40101 |
| 状态/权限异常 | — | — |

### G-08 `POST /api/tags`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `{name:"性能"}`（不传 color）；`{name:"安全",color:"#FF5733"}` | 0；默认色 `#2B5797`，指定色原样保存 |
| 跨用户 | —（标签无外部引用） | — |
| 不存在 | — | — |
| 参数错 | 空名称、名称 31 字、`color:"red"` / `"#FFF"` | 40001 |
| 状态/权限异常 | A 同名再建一次 | 40901 |

### G-08 `DELETE /api/tags/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | 删除已关联知识/代码的标签 | 0；`knowledge_tag`/`snippet_tag` 关联解除，知识与代码正文均保留 |
| 跨用户 | B token 删 A 的标签 | 40301 |
| 不存在 | 随机 id / 重复删除 | 40301 |
| 参数错 | `{id}=abc` | 40001 |
| 状态/权限异常 | 删除后知识详情 `tags[]` | 0；不含已删标签 |

---

## M4 代码资产库

### API-22 `GET /api/snippets`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `?page=1&size=10`；`language/java + tagId + keyword` 交集；`sort=copyCount,desc|createdAt,desc|title,asc` | 0；仅 A 数据，分页正确，**列表不含 `code`**，含 `projectName/tags[]/copyCount/language` |
| 跨用户 | B token 用 A 的 `tagId` 筛选 | 0；空列表 |
| 不存在 | 随机 `tagId` | 0；空列表 |
| 参数错 | `language=ruby`、`sort=unknown,asc`、`status` 类非法参数 | 40001；`size` clamp 同 API-16 |
| 状态/权限异常 | 已删除片段不应出现在列表 | 0；`total` 正确 |

### API-23 `POST /api/snippets`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `{title,code,language:"java",description,projectId,tagIds}` | 0；`copyCount=0,version=0`，`memory_item(obj_type=3)` 写入，标签关联写入 |
| 跨用户 | `projectId` 或 `tagIds` 为 B 的资源 | 40301 |
| 不存在 | 随机 `projectId/tagId` | 40301 |
| 参数错 | 空标题/空代码/标题 151 字/代码 200001 字/说明 501 字/`language=python` | 40001 |
| 状态/权限异常 | `language` 传 `"JAVA"`；不传 language | 0；归一化为 `java`；默认 `text` |

### API-42 `GET /api/snippets/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | 访问 A 的片段 | 0；返回完整 `code/copyCount/version/projectName/tags[]`，`copyCount` 不增加 |
| 跨用户 | B token 访问 A 的 `{id}` | 40301 |
| 不存在 | 随机 id / 已删除 id | 40301 |
| 参数错 | `{id}=abc` | 40001 |
| 状态/权限异常 | 复制后再次查看详情 | 0；`copyCount` 与上次复制返回值一致 |

### G-03 `PUT /api/snippets/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `{version:当前值, title, code, language:"sql", description:"", projectId:0, tagIds:[]}` | 0；`version+1`、项目置空、说明置 NULL、标签清空、索引刷新 |
| 跨用户 | B token 改 A 的片段 | 40301 |
| 不存在 | 随机 id / 已删除 id | 40301 |
| 参数错 | 缺 `version`、标题 151 字、代码 200001 字、说明 501 字、非法 language、引用 B 的项目/标签 | 校验类 40001；引用他人 40301 |
| 状态/权限异常 | `version` 过期 | 40901 |

### API-24 `POST /api/snippets/{id}/copy`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | 连续调用 2 次 | 0；均返回 `{code, content, copyCount}`，`code==content==正文`，`copyCount` 1→2 |
| 跨用户 | B token 复制 A 的片段 | 40301；A 的 `copyCount` 不变 |
| 不存在 | 随机 id / 已删除 id | 40301 |
| 参数错 | `{id}=abc` | 40001 |
| 状态/权限异常 | 复制后 GET 详情 | 0；详情 `copyCount` 同步为递增后的值 |

### G-03 `DELETE /api/snippets/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | 删除 A 的片段 | 0；`deleted=1`，清 `snippet_tag`/`memory_link`/`memory_item`；另一用户列表 `total=0` |
| 跨用户 | B token 删 A 的片段 | 40301 |
| 不存在 | 随机 id / 重复删除 | 40301 |
| 参数错 | `{id}=abc` | 40001 |
| 状态/权限异常 | 删除后详情/复制 | 40301 |

---

## M5 Bug 经验实验室

### API-25 `GET /api/bugs`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `?page=1&size=10`；`projectId/status/keyword`；`sort=createdAt,desc|updatedAt,desc|title,asc` | 0；仅 A 数据，默认按 `happenedAt,desc`；含 `hasSolution/projectName`，不含复现步骤与方案正文 |
| 跨用户 | B token 用 A 的 `projectId` 筛选 | 0；空列表 |
| 不存在 | 随机 `projectId` | 0；空列表 |
| 参数错 | `status=-1/4`、`sort=unknown,asc` | 40001；`size` clamp 同上 |
| 状态/权限异常 | 提交方案后列表复查 | 0；`hasSolution=true` |

### API-26 `POST /api/bugs`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `{title,environment,errorMessage,reproduceStep,projectId,happenedAt}` | 0；`status=0,version=0,hasSolution=false`，写 `memory_item(obj_type=4)` |
| 跨用户 | `projectId` 为 B 的项目 | 40301 |
| 不存在 | 随机 `projectId` | 40301 |
| 参数错 | 空标题/标题 201 字/环境 201 字/`status=-1/4` | 40001 |
| 状态/权限异常 | 不传 `reproduceStep`；不传 `status` | 0；允许保存（仅 INFO 日志提示），默认 `status=0` |

### API-41 `GET /api/bugs/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | 访问 A 的 Bug（提交方案前/后各一次） | 0；四段字段 + `projectName`；方案前 `solution=null`，方案后含 `cause/solution/refUrl/verified` |
| 跨用户 | B token 访问 A 的 `{id}` | 40301 |
| 不存在 | 随机 id / 已删除 id | 40301 |
| 参数错 | `{id}=abc` | 40001 |
| 状态/权限异常 | 已解决/已关闭 Bug 详情 | 0；`status=2/3`、`resolvedAt` 非空 |

### G-04 `PUT /api/bugs/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `{version:当前值, status:1}`；再 `{version:新值, status:2, projectId:0}` | 0；`version+1`，进入 2 时写 `resolvedAt`，`projectId` 置空，刷新索引 |
| 跨用户 | B token 改 A 的 Bug | 40301 |
| 不存在 | 随机 id / 已删除 id | 40301 |
| 参数错 | 缺 `version`、标题 201 字、环境 201 字、`status=-1/4`、引用 B 的项目 | 校验类 40001；引用他人 40301 |
| 状态/权限异常 | `0→2` 跳级、`1→0` 回退、`3→0` 回退、`version` 过期 | 40901 |

### API-27 `POST /api/bugs/{id}/solution`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | `{cause,solution,refUrl,verified:1}`；再次提交不同内容 | 0；1:1 upsert，状态置 2、写 `resolvedAt`、`hasSolution=true`，第二次为更新（不新增行），刷新索引 |
| 跨用户 | B token 对 A 的 Bug 提交方案 | 40301 |
| 不存在 | 随机 id / 已删除 id | 40301 |
| 参数错 | `refUrl` 256 字；`verified` 传 2 | refUrl 40001；`verified` 非 0 即 1（返回 0） |
| 状态/权限异常 | 对 `status=3` 已关闭 Bug 提交 | 40901「已关闭的 Bug 不允许再提交解决方案」 |

### API-28 `GET /api/bugs/{id}/similar`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | A 已有同主题 Bug（标题/错误信息含共同中文词或英文词） | 0；返回 ≤5 条、不含自身、`route="/bugs/{id}"`、按 `score DESC` |
| 跨用户 | B token 查 A 的 Bug 相似列表 | 40301 |
| 不存在 | 随机 id / 已删除 id | 40301 |
| 参数错 | `{id}=abc` | 40001 |
| 状态/权限异常 | 标题/错误信息全为标点无有效词项；仅 A 自身一条 Bug | 0；空数组 `[]`（检索不可用亦降级 `[]`） |

### G-04 `DELETE /api/bugs/{id}`

| 场景 | 请求要点 | 预期 code 与断言 |
| --- | --- | --- |
| 正常 | 删除 A 的 Bug | 0；`deleted=1`，删 `bug_solution`、清 `memory_link`、`memory_item` 索引 |
| 跨用户 | B token 删 A 的 Bug | 40301 |
| 不存在 | 随机 id / 重复删除 | 40301 |
| 参数错 | `{id}=abc` | 40001 |
| 状态/权限异常 | 删除后详情/方案/相似推荐 | 40301 |

---

## AC-06 知识检索联动条目（与 `smoke_m3_m5.py` 对齐）

| 场景 | 请求要点（`GET /api/search`） | 预期 code 与断言 |
| --- | --- | --- |
| 发布知识入索引 | A 建 `status=1` 知识后按中文关键词查 | 0；命中该知识 |
| 草稿不可检索 | A 建 `status=0` 知识后查其唯一词 | 0；不命中 |
| 归档默认不可见 | `status=2` 知识，`includeArchived=false` / `true` | 0；默认不命中，开启后命中 |
| 跨用户隔离 | B token 用 A 知识的唯一词查 | 0；不命中 |
| 删除后摘除 | G-02 删除后再查唯一词 | 0；不命中 |
| 多类型与单字降级 | `type=knowledge,snippet,bug`；单字词「锁」 | 0；均返回 200，单字降级 LIKE 生效 |
