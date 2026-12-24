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
