# deploy/ 部署脚本

## MySQL 8 开发数据库（P6 阶段，供本机为 MariaDB 的队友使用）

MariaDB 10.4 不支持 `FULLTEXT ... WITH PARSER ngram`，中文检索验收请用本目录的 compose 起 MySQL 8：

```bash
# 仓库根目录执行；同名环境变量必填，不要写进版本库
MYSQL_ROOT_PASSWORD=你的本地密码 docker compose -f deploy/docker-compose.dev.yml up -d
```

- 端口：宿主 3307 → 容器 3306（可用 DEVOS_DEV_MYSQL_PORT 覆盖）；库名 devos，用户 root。
- 首次启动自动执行 database/schema.sql 与 database/seed.sql；数据存于命名卷 devos-dev-mysql-data。
- 重置（清空数据并重新初始化）：`docker compose -f deploy/docker-compose.dev.yml down -v`
- 全栈 docker-compose 留待 P7 统一补齐。


## 全栈部署（P7：MySQL 8 + 后端 + 前端 Nginx）

前置：Docker 引擎与 Compose 可用；在仓库根目录执行。

```bash
cp deploy/.env.example deploy/.env
# 编辑 deploy/.env：填写 MYSQL_ROOT_PASSWORD 与 JWT_SECRET（≥32 字节，可用 openssl rand -hex 32 生成）
docker compose -f deploy/docker-compose.yml up -d --build
# 访问 http://localhost:8088（DEVOS_HTTP_PORT 可改）；验证：curl http://localhost:8088/api/health
docker compose -f deploy/docker-compose.yml down      # 停止
docker compose -f deploy/docker-compose.yml down -v   # 停止并删除数据卷（下次启动重新初始化 schema + seed）
```

| 服务 | 镜像 / 构建 | 说明 |
| --- | --- | --- |
| mysql | `mysql:8.0` | 首次启动自动导入 `../database/schema.sql` 与 `seed.sql`；数据卷 `devos-mysql-data`；默认不映射宿主端口（取消注释可映 3308） |
| backend | `../backend/Dockerfile`（Maven 3.9 + JDK 21 构建 → JRE 21 运行） | 环境变量由 compose 注入：`DB_URL`（容器网络 `mysql:3306`）、`DB_PASSWORD`=`MYSQL_ROOT_PASSWORD`、`JWT_SECRET`、`AI_PROVIDER` 等；健康检查 `curl /api/health` |
| frontend | `../frontend/Dockerfile`（Node 22 构建 → Nginx 1.27） | 静态资源 + Vue Router history 回退；`/api` 反向代理到 `backend:8080`，SSE 已关闭代理缓冲、读超时 300s |

- 演示账号：`admin / Admin@123456`、`demo / Demo@123456`（见 `database/seed.sql`）；seed 后管理员登录调用 `POST /api/admin/index/rebuild` 重建检索索引，否则演示数据暂不可被全文检索与 AI 引用。
- 环境变量模板见 `deploy/.env.example`（`deploy/.env` 已被 `.gitignore` 忽略，不要提交）。
- 校验与实跑状态（2026-12-29）：`docker compose config` 通过；**已实机 `up -d --build`**——mysql / backend / frontend 三容器全部 `healthy`；`http://localhost:8088/api/health` 返回 `status: UP, db: UP`；前端 `/` 与 `/knowledge`（history 回退）均 200；容器内库 19 张表、演示账号 admin/demo 就绪；管理员调用 `/api/admin/index/rebuild` 得 12 条索引；中文检索「缓存穿透」按知识 / Bug 分组命中；SSE（`/api/ai/chat`）经 Nginx 返回 `text/event-stream`、chunked，首事件 0.1s 到达（代理未缓冲）。
- 构建耗时与网络：容器内 Maven 直连中央仓库较慢，`backend/Dockerfile` 已默认使用阿里云镜像（`--build-arg MAVEN_MIRROR_URL=` 可覆盖）。急需快速起环境时用预构建 jar 路径：
  ```bash
  cd backend && mvn -q -B -DskipTests package && cd ..
  docker compose -f deploy/docker-compose.yml -f deploy/docker-compose.prebuilt.yml up -d
  ```
- 停止与重置：`docker compose -f deploy/docker-compose.yml down` / `down -v`（后者删除数据卷，下次启动重新导入 schema + seed）。

## 公网部署（原生方案，已上线）

本目录的 compose 方案用于本地与答辩机；公网服务器（腾讯云轻量应用服务器 Ubuntu 24.04，2 核 / 1.6 GiB 内存）采用**原生部署**以节省内存：
MySQL 8 + Nginx 静态托管与 `/api` 反代 + Spring Boot systemd 服务。

- 完整步骤、配置样例、运维手册与公网验证记录见 **[PUBLIC-DEPLOY.md](PUBLIC-DEPLOY.md)**
- 公网地址：`http://47.109.187.60`（仅开放 80；8080/3306 只监听回环）
- 凭据与密钥不入库（仓库公开），由队长单独保管
