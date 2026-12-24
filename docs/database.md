# DevOS 数据库设计说明（与 `database/schema.sql` 对应）

来源：`DevOS-03-数据库设计文档 V1.0`（2026-12-23 修订）。共 19 张表、6 个业务域；`knowledge_relation` 为逻辑名称，复用 `memory_link` 的 `src_type/src_id/dst_type/dst_id/relation` 多态字段，**不新增物理表**。

## 1. 分域与表清单

| 域 | 表 | 说明 | 归属/主键 | 删除策略 |
| --- | --- | --- | --- | --- |
| 账户 | `user` | 账号 | PK `id`，雪花 ID | 禁止物理删除用户 |
| 账户 | `user_setting` | 界面偏好与 AI 开关（1:1） | `user_id` UNIQUE，FK user | 随 user 级联（CASCADE） |
| 项目 | `project` | 开发项目 | `user_id` FK user | `deleted` 逻辑删除；归档 `status=3` + `archived_at` |
| 项目 | `project_task` | 任务 | `project_id` FK project | `deleted` 逻辑删除（随项目逻辑级联） |
| 项目 | `project_event` | 开发日志 | `project_id` FK project | 随项目隐藏（逻辑） |
| 知识 | `knowledge_category` | 分类树（≤3 层） | `user_id`、`parent_id`（0 顶级） | 删除时条目 `category_id` 置空 |
| 知识 | `tag` | 标签（知识/代码共用） | `user_id` | 删除只解除关联，不删正文 |
| 知识 | `knowledge_item` | 知识条目 | `user_id` FK user；FK category/project | `deleted` 逻辑删除；FK `ON DELETE SET NULL`（category/project） |
| 知识 | `knowledge_tag` | 知识-标签（组合 PK） | FK 双列 | `ON DELETE CASCADE` |
| 知识 | `code_snippet` | 代码片段 | `user_id` FK user；FK project | `deleted` 逻辑删除；project `SET NULL` |
| 知识 | `snippet_tag` | 代码-标签（组合 PK） | FK 双列 | `ON DELETE CASCADE` |
| 知识 | `bug_record` | Bug 记录 | `user_id` FK user；FK project | `deleted` 逻辑删除；project `SET NULL` |
| 知识 | `bug_solution` | 解决方案（1:1，`bug_id` UNIQUE） | `bug_id` FK bug_record | `ON DELETE CASCADE` |
| 记忆 | `memory_item` | 统一检索索引 | PK `id`，`user_id`，UK `(user_id,obj_type,obj_id)` | 冗余可重建，无 FK |
| 记忆 | `memory_link` | 业务资源关联（knowledge_relation） | `user_id`，UK `(user_id,src_type,src_id,dst_type,dst_id,relation)` | 无 FK，Service 校验归属并清理 |
| AI | `ai_conversation` | 会话 | `user_id` FK user | 删除时消息级联 |
| AI | `ai_message` | 消息 | `conversation_id` FK | `ON DELETE CASCADE` |
| 成长 | `learning_goal` | 学习目标 | `user_id` FK user | — |
| 成长 | `learning_record` | 学习记录 | `goal_id` FK learning_goal（可空） | goal 删除时 `ON DELETE CASCADE` |

## 2. 核心关系（ER 摘要）

```mermaid
erDiagram
  user ||--|| user_setting : "1:1"
  user ||--o{ project : "拥有"
  user ||--o{ knowledge_item : "拥有"
  user ||--o{ code_snippet : "拥有"
  user ||--o{ bug_record : "拥有"
  user ||--o{ ai_conversation : "拥有"
  user ||--o{ learning_goal : "拥有"
  user ||--o{ tag : "维护"
  user ||--o{ knowledge_category : "维护"
  project ||--o{ project_task : "包含"
  project ||--o{ project_event : "记录"
  project ||--o{ knowledge_item : "关联(可空)"
  project ||--o{ code_snippet : "关联(可空)"
  project ||--o{ bug_record : "关联(可空)"
  knowledge_category ||--o{ knowledge_item : "分类"
  knowledge_item ||--o{ knowledge_tag : ""
  tag ||--o{ knowledge_tag : ""
  tag ||--o{ snippet_tag : ""
  code_snippet ||--o{ snippet_tag : ""
  bug_record ||--|| bug_solution : "1:1"
  ai_conversation ||--o{ ai_message : ""
  learning_goal ||--o{ learning_record : ""
  project ||--o{ memory_link : "多态关联(无FK)"
  knowledge_item ||--o{ memory_link : "多态关联(无FK)"
  code_snippet ||--o{ memory_link : "多态关联(无FK)"
  bug_record ||--o{ memory_link : "多态关联(无FK)"
```

> 实线 = 数据库外键关系；`memory_item` 为逻辑检索索引（无外键，通过 `obj_type + obj_id` 定位源记录，可重建）；`memory_link` 为业务资源关联表（无外键，由 M6 MemoryLinkService 统一写入与校验归属）。

## 3. 索引设计

按文档表 5-1 实现：

| 表 | 索引 | 类型 | 字段 |
| --- | --- | --- | --- |
| user | `uk_user_username` / `uk_user_email` | 唯一 | username / email |
| project | `idx_project_user_status` / `uk_project_user_name` | 普通 / 唯一 | (user_id,status,last_active_at) / (user_id,name,deleted) |
| project_task | `idx_task_project_status` / `idx_task_due` | 普通 | (project_id,status,priority) / (user_id,due_date) |
| project_event | `idx_event_project` | 普通 | (project_id,created_at) |
| knowledge_item | `idx_know_user_status` / `idx_know_category` / `idx_know_title` | 普通 | (user_id,status,updated_at) / (category_id) / (title) |
| tag | `uk_tag_user_name` | 唯一 | (user_id,name) |
| code_snippet | `idx_snippet_user_lang` | 普通 | (user_id,language,updated_at) |
| bug_record | `idx_bug_user_status` | 普通 | (user_id,status,happened_at) |
| memory_item | `uk_memory_obj` / `ft_memory_search` | 唯一 / 全文 | (user_id,obj_type,obj_id) / search_text（WITH PARSER ngram） |
| memory_link | `uk_link` | 唯一 | (user_id,src_type,src_id,dst_type,dst_id,relation) |
| ai_message | `idx_msg_conv` | 普通 | (conversation_id,created_at) |
| learning_record | `idx_record_user_date` | 普通 | (user_id,record_date) |

实施建议补充（文档索引清单未列）：

| 索引 | 用途 |
| --- | --- |
| `memory_link.idx_link_dst (user_id,dst_type,dst_id)` | 详情页反查关联（按目标反查） |
| `ai_conversation.idx_conv_user_updated (user_id,updated_at)` | API-43 会话列表过滤+排序 |
| `learning_goal.idx_goal_user_status (user_id,status)` | API-36 按状态查询目标 |
| `knowledge_category.uk_knowledge_category_parent_name (user_id,parent_id,name)` | 落实“同一父级下分类名唯一”；为此 `parent_id` 设为 `NOT NULL DEFAULT 0`（NULL 不参与唯一约束） |

## 4. 数据字典（枚举）

| 字段 | 取值 |
| --- | --- |
| project.status | 0 规划中 → 1 进行中 → 2 维护中 → 3 已归档（可回到 1） |
| project_task.status | 0 待办 / 1 进行中 / 2 已完成 / 3 已取消 |
| project_task.priority | 0 低 / 1 中 / 2 高 / 3 紧急 |
| bug_record.status | 0 待处理 → 1 排查中 → 2 已解决 → 3 已关闭 |
| knowledge_item.status | 0 草稿 / 1 已发布 / 2 已归档 |
| knowledge_item.source_type | 1 手工创建 / 2 AI 问答保存 / 3 Bug 转化 |
| memory_item.obj_type | 1 项目 / 2 知识 / 3 代码 / 4 Bug / 5 学习记录 |
| memory_link.src_type / dst_type | 1 项目 / 2 知识 / 3 代码 / 4 Bug |
| memory_link.relation | belong / related / solve / cite |
| project_event.event_type | 0 手工记录 / 1 任务变更 / 2 内容关联 / 3 状态流转 |
| project_event.ref_type | 1 知识 / 2 代码 / 3 Bug / 4 任务 |
| ai_message.role | 0 用户 / 1 模型 |
| learning_goal.status | 0 进行中 / 1 已完成 / 2 已放弃 |
| code_snippet.language | java / sql / js / ts / vue / shell / text |
| user.role / user.status | 0 USER / 1 ADMIN；0 正常 / 1 禁用 |

## 5. 执行与校验记录

- 环境：MySQL 8.0.44（本机 3306），`DB_PASSWORD` 取自用户环境变量，`DB_USER=root`（已确认，本地开发默认账号；环境变量未设置时默认 root）。
- 执行 `database/schema.sql` 成功：`devos` 库 19 张表；`memory_item` 的 `ft_memory_search`（FULLTEXT，ngram）存在；`ngram_token_size=2`。
- 注：`schema.sql` 头部含 `DROP TABLE`，仅用于初始化/重建。

## 6. 与设计文档的偏差（2026-12-24 已确认定稿）

1. `knowledge_category.parent_id` 由 `NULL DEFAULT 0` 改为 `NOT NULL DEFAULT 0` —— 已确认并已落 `schema.sql`（保证唯一索引生效）。
2. 补充 4 个索引（`memory_link.idx_link_dst`、`ai_conversation.idx_conv_user_updated`、`learning_goal.idx_goal_user_status`、`knowledge_category.uk_knowledge_category_parent_name`）—— 已确认并已落 `schema.sql`。
3. `uk_project_user_name(user_id,name,deleted)` 二次软删同名项目唯一键冲突（Q1）—— 已确认：软删时把 `name` 改写为 `原名#del#{id}` 再置 `deleted=1`（M2 `ProjectService.delete` 已实现）。
4. `learning_goal` 无完成时间字段（Q4）→ 用 `status=1` + `updated_at` 近似；`code_snippet` 无分类字段、语言枚举无 `other`（Q5）→ 不新增字段，按文档原枚举 —— 已确认。
5. `memory_link` 语义（原两条描述矛盾）—— 已确认：`memory_link` 是业务资源关联表（`knowledge_relation` 按 `src_type/src_id/dst_type/dst_id/relation` 多态存储，类型 1 项目 / 2 知识 / 3 代码 / 4 Bug，关系词 belong/related/solve/cite），不用于 `memory_item` 之间关系；`schema.sql` 表注释已同步修正。
6. 知识↔项目关联双写 —— 已确认：`knowledge_item.project_id` 是“知识所属项目”的单一投影（项目概览 `knowledgeCount`、知识列表 `projectId` 筛选均以它为准）；M6 `MemoryLinkService.create()` 在写入知识(2)↔项目(1) 的 `memory_link` 时同步把 `knowledge_item.project_id` 置为该 `projectId`（最近一次关联为准），`delete()` 解除关联后若该知识与该项目的关联已不存在则把 `project_id` 置 NULL；项目删除时 M2 已置空并清理关联。
