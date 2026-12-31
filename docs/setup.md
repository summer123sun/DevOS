# 本地环境与启动说明

## 1. 本机环境盘点（2026-12-23 实测）

| 组件 | 版本 / 路径 | 状态 |
| --- | --- | --- |
| JDK | 21.0.7（`D:\Program Files\Java\jdk-21`） | 可用 |
| Maven | 3.9.16（`D:\apache-maven-3.9.16`，未加入 PATH） | 可用，需显式加 PATH 或写全路径 |
| Node.js | 24.14.0，npm 11.9.0（registry：npmmirror） | 可用 |
| MySQL | 8.0.44，`127.0.0.1:3306`，服务运行中 | 可用 |
| Redis | 未运行（phpstudy 自带） | 可选，本期不依赖 |
| Docker | 29.9.3 | 可用（P7 部署阶段再用） |
| Git | 2.51.0 | 可用 |

数据库连接方式：本机用户环境变量已设置 `DB_PASSWORD`（root 密码），未设置 `DB_USER`；本期本地开发确认 `DB_USER=root`（已确认，环境变量未设置时默认 root）。密码仅从环境变量读取，不写入任何提交文件。

## 2. 环境变量

模板见根目录 `.env.example`（复制为 `.env` 后填写，`.env` 已被 `.gitignore` 忽略）。

| 变量 | 说明 | 本地取值 |
| --- | --- | --- |
| `DB_URL` | JDBC 连接串 | `jdbc:mysql://localhost:3306/devos?...&serverTimezone=Asia/Shanghai` |
| `DB_USER` | 数据库账号 | `root`（已确认） |
| `DB_PASSWORD` | 数据库密码 | 读取系统环境变量，不落盘 |
| `JWT_SECRET` | HS256 密钥，≥ 32 字节 | 开发时由本地 `.env` 提供 |
| `JWT_EXPIRE_HOURS` | 令牌有效期 | 2 |
| `AI_PROVIDER` | AI 模式：`mock` / `openai-compatible` | `mock` |
| `AI_BASE_URL` / `AI_API_KEY` / `AI_MODEL` | 真实模型配置（P6 接入时填写） | 暂空 |

## 3. 数据库初始化（已验证）

```bash
cd /d/summer/JAVAcode/DevOs
MYSQL_PWD="$DB_PASSWORD" mysql -uroot --default-character-set=utf8mb4 < database/schema.sql
```

已执行结果：`devos` 库创建成功，19 张表齐全，`memory_item.ft_memory_search` 全文索引（ngram）创建成功，`ngram_token_size=2`。

> `schema.sql` 含 `DROP TABLE`，仅用于开发期重建，已有业务数据时不得重跑。

### 3.1 演示数据 seed.sql（已实测）

```bash
MYSQL_PWD="$DB_PASSWORD" mysql -uroot --default-character-set=utf8mb4 < database/seed.sql
```

- 账号：`admin / Admin@123456`（管理员）、`demo / Demo@123456`（普通用户，自带示例项目/知识/代码/Bug/学习目标/学习记录）。
- 脚本全部使用 `INSERT IGNORE`，可重复执行；种子数据不直接写 `memory_item`。
- 执行后以管理员身份登录并重建一次索引：`POST /api/admin/index/rebuild`（或网页端搜索前由管理员触发），否则演示数据暂不可被全文检索与 AI 问答引用。

### 3.2 用 Docker 起 MySQL 8（队友本机推荐）

> 注意：MariaDB 10.4 不支持 `FULLTEXT ... WITH PARSER ngram`，`schema.sql` 无法实跑，中文检索与 API-28 也无法复测，必须使用 MySQL 8。

```bash
# 在仓库根目录执行；首次启动会自动导入 database/schema.sql 与 database/seed.sql
MYSQL_ROOT_PASSWORD=你的本地开发密码 docker compose -f deploy/docker-compose.dev.yml up -d
# 连接参数（后端环境变量）：DB_URL=jdbc:mysql://localhost:3307/devos?...&serverTimezone=Asia/Shanghai  DB_USER=root  DB_PASSWORD=上面设置的密码
# 重新初始化（清空数据卷）：docker compose -f deploy/docker-compose.dev.yml down -v 然后再 up
```

- 端口映射 `3307 → 3306`，避免与本机 3306 上已有的 MariaDB/MySQL 冲突；本机已有 MySQL 8 的可直接用 3306。
- `docker-compose.dev.yml` 由队长维护；数据卷 `devos-dev-mysql-data` 仅在首次初始化时执行 `docker-entrypoint-initdb.d` 里的 schema/seed。

### 3.3 全栈 Docker 部署（P7，配置已提供，未实机 up）

```bash
cd /d/summer/JAVAcode/DevOs
cp deploy/.env.example deploy/.env    # 填 MYSQL_ROOT_PASSWORD 与 JWT_SECRET（≥32 字节）
docker compose -f deploy/docker-compose.yml up -d --build
# 前端：http://localhost:8088（DEVOS_HTTP_PORT 可改）；健康检查：http://localhost:8088/api/health
docker compose -f deploy/docker-compose.yml down -v   # 停止并清空数据卷
```

- 服务：`mysql`（mysql:8.0，自动导入 schema + seed）、`backend`（backend/Dockerfile，Maven + JRE 21）、`frontend`（frontend/Dockerfile，Node 构建 + Nginx，`/api` 反代 backend:8080，SSE 不做代理缓冲）。
- 详细说明与变量表见 `deploy/README.md` 与 `deploy/.env.example`。
- 状态（2026-12-29）：`config` 通过，且**已实机 `up -d --build`**——三容器全部 `healthy`，前端 8088 可访问并正常代理 `/api` 与 SSE 流式。快速路径（先在本机 `mvn package` 再起容器）：`docker compose -f deploy/docker-compose.yml -f deploy/docker-compose.prebuilt.yml up -d`。


### 3.4 公网部署（原生方案，已上线）

云服务器（Ubuntu 24.04.2 / 2 核 / 1.6 GiB 内存）采用原生部署：MySQL 8.0.46 + Nginx 1.24（前端静态托管 + `/api` 反代，SSE 关闭缓冲）+ Spring Boot systemd 服务（仅监听 127.0.0.1:8080）。

- 公网地址：`http://47.109.187.60`；安全组仅开放 80（22 为 SSH）。
- 部署步骤、systemd 单元、Nginx 站点、备份与运维手册见 `deploy/PUBLIC-DEPLOY.md`。
- 首次演示前管理员调用一次 `POST /api/admin/index/rebuild` 重建检索索引。
- 凭据与密钥不入库（仓库公开），由队长单独保管。

## 4. 启动命令（P1～P6 已实测）

后端（已验证：`mvn test` 6/6 通过、`mvn package` 成功、`java -jar` 启动后 `/api/health` 返回 code=0、M1 接口冒烟 32/32 通过、M2/M6/M7/M8 冒烟 109/109 通过）：

```bash
export PATH="/d/apache-maven-3.9.16/bin:$PATH"
cd /d/summer/JAVAcode/DevOs/backend
# JWT_SECRET 至少 32 字节，不写入仓库；每次启动前生成
export JWT_SECRET="$(openssl rand -hex 32)"
mvn -q -DskipTests package
java -jar target/devos-backend-0.1.0.jar     # 或 mvn spring-boot:run（同一份配置）
# 健康检查：curl http://localhost:8080/api/health
# DB_PASSWORD 直接从系统环境变量继承，无需 export
```

前端（已验证：`npm install`、`npm run build` 通过；dev 服务器经 `/api` 代理对真实后端连通）：

```bash
cd /d/summer/JAVAcode/DevOs/frontend
npm install
npm run dev      # http://localhost:5173，/api 代理到 http://localhost:8080
npm run build    # 产物在 frontend/dist
```

> 已装依赖版本：vue 3.5.48、vue-router 4.6.5、pinia 2.3.1、element-plus 2.14.10、axios 1.23.0、vite 5.4.21、typescript 5.6.3。

## 5. 说明

- 时间约定：数据库 `DATETIME` 按东八区存储，响应 `timestamp` 格式 `yyyy-MM-dd HH:mm:ss`（UTC+8）。
- 主键为 19 位雪花 ID，JSON 中统一以字符串传输，避免 JS 精度丢失。
- Maven 当前不在 PATH，执行前需临时 `export PATH`（或改用 `D:/apache-maven-3.9.16/bin/mvn`）。

## 6. GitHub 远端协作

- 远端：`git@github.com:summer123sun/DevOS.git`（HTTPS：https://github.com/summer123sun/DevOS ）；公开仓库。
- 分支：`main` 稳定交付、`dev` 集成、`feature/knowledge-assets`（队友 B）、`feature/frontend-ai`（队友 C）、`feature/core-*`（队长）。
- 队友首次拉取：`git clone git@github.com:summer123sun/DevOS.git`，然后 `git checkout dev`；开发前从 `dev` 切自己的功能分支。
- 邀请协作者：仓库 Settings → Collaborators（或由队长执行 `gh api -X PUT repos/summer123sun/DevOS/collaborators/<用户名> -f permission=push`）。
- 合并：功能分支 → PR 或本地合并到 `dev` → 联调通过后队长合入 `main`。


> 新用户第一次上手请看 [docs/user-guide.md](user-guide.md)：包含三种启动方式、5 分钟初始化步骤、8 个模块的分步用法与常见问题。
