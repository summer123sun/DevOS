# DevOS 公网部署说明（原生方案）

> 对应环境：腾讯云轻量应用服务器 `Ubuntu-hcxml`（Ubuntu 24.04.2 LTS，2 核 / 1.6 GiB 内存 / 40 GiB 磁盘）
> 公网地址：`http://47.109.187.60`　部署日期：2026-12-31　对应仓库版本：`v0.1.0`
> 本文件不包含任何口令与密钥（仓库为公开仓库，凭据由队长单独保管）。

## 1. 部署拓扑

```text
公网 47.109.187.60:80
        │  （安全组仅开放 80；22 为 SSH）
        ▼
   Nginx 1.24  ── /var/www/devos（前端 dist，history 回退）
        │  /api/ 反向代理（关闭代理缓冲，支持 SSE）
        ▼
 127.0.0.1:8080  Spring Boot 3.3.5 / JRE 21（systemd: devos-backend）
        │  DB_URL → 127.0.0.1:3306/devos
        ▼
 127.0.0.1:3306  MySQL 8.0.46（ngram 全文索引，ngram_token_size=2）
```

- 公网只暴露 **80**；后端 8080 与 MySQL 3306 均只监听回环地址（`SERVER_ADDRESS=127.0.0.1`）。
- 选型说明：本机内存仅 1.6 GiB，原生部署比 Docker 全栈省内存（Docker 需额外常驻 MySQL 镜像），且与仓库内 `deploy/docker-compose.yml` 的容器方案互不冲突，两套并存。

## 2. 服务器与组件版本

| 组件 | 版本 / 路径 | 说明 |
| --- | --- | --- |
| 操作系统 | Ubuntu 24.04.2 LTS，内核 6.8 | 4 GiB swap 已就绪 |
| Java | OpenJDK 21.0.13.1（`/usr/bin/java`） | 后端运行时，`-Xms256m -Xmx640m` |
| Nginx | 1.24.0（Ubuntu 包） | 静态托管 + `/api` 反代 |
| MySQL | 8.0.46（Ubuntu 包） | `ngram_token_size=2`；`memory_item.ft_memory_search` 为 `FULLTEXT (search_text) WITH PARSER ngram` |
| 备份 | `mysqldump` + `/etc/cron.d/devos-backup` | 每日 03:15，保留 7 天 |

## 3. 目录与账户布局

| 路径 | 内容 |
| --- | --- |
| `/opt/devos/app.jar` | 后端可执行 jar（33 MB，由 `backend/target/devos-backend-0.1.0.jar` 上传） |
| `/var/www/devos` | 前端静态产物（`frontend/dist`，1.9 MB） |
| `/etc/devos/devos.env` | 运行期环境变量，权限 640、属主 `devos`；含 `DB_URL`、`DB_USER`、`DB_PASSWORD`、`JWT_SECRET`、`JWT_EXPIRE_HOURS`、`AI_PROVIDER`、`CORS_ALLOWED_ORIGINS`、`SERVER_ADDRESS` |
| `/etc/systemd/system/devos-backend.service` | 后端服务单元（`systemctl enable --now devos-backend`） |
| `/etc/nginx/sites-available/devos` | Nginx 站点（`ln -s` 到 `sites-enabled`，默认站点已移除） |
| `/var/backups/devos/devos-YYYYmmdd-HHMMSS.sql.gz` | 数据库备份 |
| 数据库 | 库 `devos`（utf8mb4 / utf8mb4_0900_ai_ci）、应用账号 `devos@localhost`、19 张表 |
| 运行账号 | 系统用户 `devos`（`--no-create-home --shell /usr/sbin/nologin`），后端以其身份运行 |

## 4. 部署步骤（可复现）

```bash
# 1) 运行时
apt-get update && apt-get install -y mysql-server nginx openjdk-21-jre-headless curl
systemctl enable --now mysql nginx

# 2) 数据库：建库与应用账号、导入表结构与演示数据
mysql -uroot -e "CREATE DATABASE IF NOT EXISTS devos DEFAULT CHARACTER SET utf8mb4 DEFAULT COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'devos'@'localhost' IDENTIFIED BY '<应用口令>';
GRANT ALL PRIVILEGES ON devos.* TO 'devos'@'localhost'; FLUSH PRIVILEGES;"
mysql -uroot --default-character-set=utf8mb4 < database/schema.sql
mysql -uroot --default-character-set=utf8mb4 < database/seed.sql

# 3) 产物：本地构建后上传
cd backend && mvn -q -B -DskipTests package      # → target/devos-backend-0.1.0.jar
cd ../frontend && npm run build                  # → dist/
#   上传 jar → /opt/devos/app.jar；dist 内容 → /var/www/devos/

# 4) 运行期环境变量（密钥只在本机生成，不入库）
mkdir -p /etc/devos
DBPW=$(openssl rand -hex 12); JWTS=$(openssl rand -hex 32)
cat > /etc/devos/devos.env <<EOF
DB_URL=jdbc:mysql://127.0.0.1:3306/devos?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
DB_USER=devos
DB_PASSWORD=$DBPW
JWT_SECRET=$JWTS
JWT_EXPIRE_HOURS=2
AI_PROVIDER=mock
CORS_ALLOWED_ORIGINS=http://47.109.187.60
SERVER_ADDRESS=127.0.0.1
EOF
chmod 640 /etc/devos/devos.env && chown devos:devos /etc/devos/devos.env

# 5) 写 systemd 与 Nginx（见第 5 节样例）后启动
systemctl daemon-reload && systemctl enable --now devos-backend nginx

# 6) 首次演示前重建检索索引（seed 不写 memory_item）
#    管理员登录后：curl -X POST http://127.0.0.1:8080/api/admin/index/rebuild -H "Authorization: Bearer <管理员 token>"
```

## 5. 配置样例

**systemd 单元** `/etc/systemd/system/devos-backend.service`

```ini
[Unit]
Description=DevOS Backend (Spring Boot)
After=network-online.target mysql.service
Wants=network-online.target
Requires=mysql.service

[Service]
Type=simple
User=devos
Group=devos
WorkingDirectory=/opt/devos
EnvironmentFile=/etc/devos/devos.env
ExecStart=/usr/bin/java -Xms256m -Xmx640m -Duser.timezone=Asia/Shanghai -jar /opt/devos/app.jar
Restart=always
RestartSec=5
SuccessExitStatus=143
StandardOutput=journal
StandardError=journal

[Install]
WantedBy=multi-user.target
```

**Nginx 站点** `/etc/nginx/sites-available/devos`

```nginx
server {
    listen 80 default_server;
    listen [::]:80 default_server;
    server_name _;

    root /var/www/devos;
    index index.html;
    client_max_body_size 10m;

    gzip on;
    gzip_min_length 1k;
    gzip_types text/plain text/css application/json application/javascript application/xml image/svg+xml;

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header Connection "";
        proxy_buffering off;      # SSE：/api/ai/chat 必须关闭缓冲
        proxy_cache off;
        proxy_read_timeout 300s;
        proxy_send_timeout 300s;
    }

    location / {
        try_files $uri $uri/ /index.html;   # Vue Router history 回退
    }
}
```

**备份**：`/usr/local/bin/devos-backup.sh`（`mysqldump --single-transaction --no-tablespaces ... | gzip`）与 `/etc/cron.d/devos-backup`（每日 03:15，保留 7 天）。

## 6. 运维手册

| 操作 | 命令 |
| --- | --- |
| 查看后端日志 | `journalctl -u devos-backend -f` |
| 查看访问日志 | `tail -f /var/log/nginx/access.log` |
| 重启后端 / 前端 | `systemctl restart devos-backend` / `systemctl restart nginx` |
| 版本升级 | 覆盖 `/opt/devos/app.jar` 与 `/var/www/devos/` 后 `systemctl restart devos-backend && systemctl reload nginx` |
| 手动备份 | `/usr/local/bin/devos-backup.sh` |
| 恢复备份 | `zcat /var/backups/devos/devos-*.sql.gz \| mysql -udevos -p devos` |
| 资源占用 | `free -m`、`df -h /`、`journalctl -u devos-backend --since -1h \| tail` |

## 7. 公网验证记录（2026-12-31）

| 检查项 | 结果 |
| --- | --- |
| 首页 | `GET http://47.109.187.60/` → 200 |
| 后端健康（经 Nginx） | `/api/health` → `code=0, status=UP, db=UP` |
| 前端路由 | `/projects`、`/knowledge`、`/snippets`、`/bugs`、`/search`、`/ai`、`/dashboard`、`/growth`、`/memory-graph` 全部 200（history 回退正常） |
| 浏览器实机 | 登录 `demo` 成功，9 条路由控制台错误 0、接口 4xx/5xx 0，Aurora 主题渲染正常 |
| 数据与检索 | 知识 3 / 片段 2 / Bug 1；管理员重建索引 12 条；中文检索「缓存穿透」按知识 1、Bug 1 分组命中 |
| SSE | `/api/ai/chat` 返回 `text/event-stream;charset=UTF-8`，事件序列 `meta→delta×N→done` 共 16 个，**首事件 0.189s** 到达（未缓冲） |
| 端口暴露 | 公网仅 80；8080、3306 仅监听回环（`ss -ltnp` 验证），外部探测 8080 拒绝 |
| 备份 | 每日 03:15 自动执行，备份含 19 张表与账号数据 |

## 8. 安全说明与后续建议

- 仓库公开，**服务器口令、数据库口令、JWT 密钥与演示账号口令均未写入仓库**，由队长单独保管；`seed.sql` 中的演示口令仅用于本地开发环境，公网部署后已全部轮换。
- 公网演示账号口令已在部署当天轮换（种子口令 `Admin@123456` / `Demo@123456` 现返回 `40101`）。
- 后续建议（按优先级）：
  1. 绑定域名 + HTTPS（Let's Encrypt 自动续签），避免明文 HTTP；
  2. 安全组最小化：只保留 22 / 80 / 443，禁止 3306 / 8080；
  3. SSH 改用密钥登录并关闭 root 口令登录（`PasswordAuthentication no`）；
  4. 后端容器/进程资源上限已在 JVM 参数中约束，若后续扩容可加 `systemd` 的 `MemoryMax`；
  5. 定期验证备份可恢复性（`down -v` 后用备份恢复演练）。
