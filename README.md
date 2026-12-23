# DevOS（Developer Operating System）

面向个人开发者的 AI 原生知识与开发管理工作空间：把项目、任务、技术笔记、可复用代码、Bug 排查经验与学习记录集中管理，通过统一搜索、内容关联和 AI 问答，形成可检索、可关联、可复用的个人数字资产。

## 当前进度

| 阶段 | 内容 | 状态 |
| --- | --- | --- |
| P0 方案与仓库 | 文档基线、ER/表结构、`database/schema.sql`、`docs/api.md`、实施方案 | 已完成 |
| P1 账户与认证（M1） | Spring Boot 3 骨架 + JWT 注册/登录/资料/改密/偏好 + 前端登录/注册/布局/设置页 | 已完成（2026-12-24） |
| P2～P7 | 项目 / 知识资产 / 记忆搜索 / AI 助手 / 工作台成长 / 部署 | 见 [docs/plan.md](docs/plan.md) |

远端仓库：<https://github.com/summer123sun/DevOS>（公开）　协作约定与分工：[docs/team-assignment.md](docs/team-assignment.md)

## 基线文档

| 文件 | 版本 | 说明 |
| --- | --- | --- |
| `DevOS-01-项目需求文档.docx` | V1.1（2026-12-23 修订） | 需求基线：M1～M8、FR、UC、AC-01～AC-09 |
| `DevOS-02-设计文档.docx` | V1.0（2026-12-23 修订） | 架构、模块、API-01～API-48、关键机制 |
| `DevOS-03-数据库设计文档.docx` | V1.0（2026-12-23 修订） | 19 张表字段级定义、索引、数据字典 |
| `DevOS-04-界面原型文档.docx` | V1.0（2026-12-23 修订） | 9 个页面、交互与接口映射 |
| `DevOS-AI开发执行交接包.docx` | V1.0 | 实施约束、阶段交付格式、验收清单 |

## 仓库结构

```text
devos/
├─ backend/                 # Spring Boot 3.3.5 + Java 21 + MyBatis-Plus + Security/JWT（M1 已实现）
├─ frontend/                # Vue 3 + TS + Vite + Element Plus（登录/注册/布局/设置/占位页已实现）
├─ database/
│  ├─ schema.sql            # 19 张表 DDL（已在 MySQL 8.0.44 实跑验证）
│  └─ seed.sql              # 演示数据（待 M1 后补充）
├─ docs/
│  ├─ architecture.md       # 方案文档：现状检查、需求拆分、架构、目录建议
│  ├─ database.md           # 数据库设计说明、实施建议与待确认项
│  ├─ api.md                # API 草案：API-01～API-48 + 补充建议接口
│  ├─ plan.md               # 分阶段实施计划与进展记录
│  ├─ team-assignment.md    # 三人分工任务书与协作规则
│  └─ setup.md              # 本地环境、环境变量、启动与 GitHub 协作说明
├─ deploy/                  # Nginx / Docker Compose（P7 补充）
├─ .env.example
└─ .gitignore
```

## 技术栈

- 前端：Vue 3 + TypeScript + Vite + Vue Router + Pinia + Element Plus + Axios
- 后端：Java 21 + Spring Boot 3 + Spring Security + JWT + MyBatis-Plus
- 数据库：MySQL 8.0（InnoDB / utf8mb4 / ngram 全文索引）；Redis 可选
- AI：统一 `AiService` 接口，当前默认 `mock` 模式（环境变量 `AI_PROVIDER=mock`），密钥只放后端环境变量

## 数据库初始化

```bash
# DB_PASSWORD 读取本机用户环境变量，不在命令或文件中明文出现
MYSQL_PWD="$DB_PASSWORD" mysql -uroot --default-character-set=utf8mb4 < database/schema.sql
```

执行后会创建 `devos` 库与 19 张表。校验：

```bash
MYSQL_PWD="$DB_PASSWORD" mysql -uroot -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='devos';"
# 预期输出 19
```

## 相关文档

- 实施方案与待确认事项：[docs/plan.md](docs/plan.md)
- 架构与需求追踪：[docs/architecture.md](docs/architecture.md)
- 数据库说明：[docs/database.md](docs/database.md)
- API 草案：[docs/api.md](docs/api.md)
- 环境与启动：[docs/setup.md](docs/setup.md)
