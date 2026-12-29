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
- 校验状态：`docker compose -f deploy/docker-compose.yml config` 已通过（2026-12-29）；本机 Docker daemon 当时未运行，**尚未实机 `up --build`**，启动 Docker 后需复测容器健康检查与前端代理。
