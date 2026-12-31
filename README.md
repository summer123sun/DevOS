# DevOS（Developer Operating System）

面向个人开发者的 AI 原生知识与开发管理工作空间：把项目、任务、技术笔记、可复用代码、Bug 排查经验与学习记录集中管理，通过统一搜索、内容关联和 AI 问答，形成可检索、可关联、可复用的个人数字资产。

## 当前进度

| 阶段 | 内容 | 状态 |
| --- | --- | --- |
| P0 方案与仓库 | 文档基线、ER/表结构、`database/schema.sql`、`docs/api.md`、实施方案 | 已完成 |
| P1 账户与认证（M1） | Spring Boot 3 骨架 + JWT 注册/登录/资料/改密/偏好 + 前端登录/注册/布局/设置页 | 已完成（2026-12-24） |
| P2～P3 项目与资产（M2～M5） | M2 项目管理 + 前端项目页（队长）；M3～M5 知识/代码/Bug 全栈（队友 B） | **已完成**（2026-12-31）：M3～M5 后端冒烟 157/157 通过，知识/代码/Bug 页面与接口合入 dev |
| P4～P6 记忆 / AI / 工作台成长 | M6 检索与关联、M7 AI 助手 Mock、M8 工作台/成长/导出/管理统计（队长）；前端组件与搜索/AI/工作台/成长四页（队友 C） | **已完成**（2026-12-31）：前端四页按 D12 合入并统一 Aurora 主题，回归 109+13+157 通过 |
| P7 集成验收与部署 | AC-01～AC-09 验收留证、`deploy/`、README 收口 | **已完成**（2026-12-31）：Docker 全栈实跑通过（三容器 healthy）、验收记录定稿、演示脚本与 PPT 大纲交付、`main` 打 tag `v0.1.0` |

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
├─ backend/                 # Spring Boot 3.3.5 + Java 21 + MyBatis-Plus + Security/JWT（M1/M2/M6/M7/M8 已实现，M3～M5 待队友 B）
├─ frontend/                # Vue 3 + TS + Vite + Element Plus（账户页 + 项目列表/详情已实现，其余页面待补）
├─ database/
│  ├─ schema.sql            # 19 张表 DDL（已在 MySQL 8.0.44 实跑验证）
│  └─ seed.sql              # 演示账号（admin/demo）与演示数据
├─ docs/
│  ├─ acceptance.md        # AC-01～AC-09 验收记录与证据
│  ├─ architecture.md       # 方案文档：现状检查、需求拆分、架构、目录建议
│  ├─ database.md           # 数据库设计说明、实施建议与待确认项
│  ├─ api.md                # API 草案：API-01～API-48 + 补充建议接口
│  ├─ plan.md               # 分阶段实施计划与进展记录
│  ├─ team-assignment.md    # 三人分工任务书与协作规则
│  └─ setup.md              # 本地环境、环境变量、启动与 GitHub 协作说明
├─ deploy/                  # Docker Compose：dev MySQL 8 与全栈（mysql + backend + frontend）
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

### 演示数据（seed.sql）

```bash
# 在 schema.sql 之后执行；全部 INSERT IGNORE，可重复执行
MYSQL_PWD="$DB_PASSWORD" mysql -uroot --default-character-set=utf8mb4 < database/seed.sql

# 登录管理员后重建一次全文索引（演示数据不直接写 memory_item）
curl -s -X POST http://localhost:8080/api/admin/index/rebuild -H "Authorization: Bearer <管理员 token>"
```

| 账号 | 密码 | 角色 | 说明 |
| --- | --- | --- | --- |
| `admin` | `Admin@123456` | 管理员（role=1） | 可访问 `/api/admin/stats`、`/api/admin/index/rebuild` |
| `demo` | `Demo@123456` | 普通用户（role=0） | 自带 2 个项目、3 个任务、3 条知识、2 个代码片段、1 条 Bug（含解决方案）、2 个学习目标、4 条学习记录与 2 条内容关联 |

> 演示口令仅用于课程演示，不得用于生产环境。

## Docker 全栈部署

```bash
cp deploy/.env.example deploy/.env     # 填 MYSQL_ROOT_PASSWORD、JWT_SECRET
docker compose -f deploy/docker-compose.yml up -d --build
# 前端 http://localhost:8088 ，健康检查 http://localhost:8088/api/health
```

服务：mysql:8.0（首次启动导入 schema + seed）、backend（Maven + JRE 21 镜像）、frontend（Node 构建 + Nginx 托管并反代 `/api`）。说明见 [deploy/README.md](deploy/README.md)。仅需 MySQL 8 开发库时用 `deploy/docker-compose.dev.yml`。

## 交付与演示

| 内容 | 位置 |
| --- | --- |
| 验收记录与证据（AC-01～AC-09） | [docs/acceptance.md](docs/acceptance.md) |
| 新手上手教程（跑起来 + 各模块怎么用 + FAQ） | [docs/user-guide.md](docs/user-guide.md) |
| 答辩演示动线脚本（开场 + 3 分钟主线 + 总结） | [docs/demo-script.md](docs/demo-script.md) |
| 答辩 PPT 大纲与讲稿要点 | [docs/presentation-outline.md](docs/presentation-outline.md) |
| 发布说明（v0.1.0） | [docs/release-notes-v0.1.0.md](docs/release-notes-v0.1.0.md) |
| 队友 B 交接材料与 AC 截图 | `handoff/team-b/` |
| 公网部署 | [deploy/PUBLIC-DEPLOY.md](deploy/PUBLIC-DEPLOY.md)（MySQL 8 + Nginx + systemd 原生方案，公网 http://47.109.187.60） |

演示环境：Docker 全栈启动后访问 <http://localhost:8088>（账号 `admin / Admin@123456`、`demo / Demo@123456`）；或本地 `npm run dev`（5173）+ `java -jar`（8080）。首次演示前请管理员调用一次 `POST /api/admin/index/rebuild` 重建检索索引。

## 相关文档

- 实施方案与待确认事项：[docs/plan.md](docs/plan.md)
- 架构与需求追踪：[docs/architecture.md](docs/architecture.md)
- 数据库说明：[docs/database.md](docs/database.md)
- API 草案：[docs/api.md](docs/api.md)
- 环境与启动：[docs/setup.md](docs/setup.md)
