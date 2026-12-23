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

数据库连接方式：本机用户环境变量已设置 `DB_PASSWORD`（root 密码），未设置 `DB_USER`；本期本地开发假定 `DB_USER=root`（待确认）。密码仅从环境变量读取，不写入任何提交文件。

## 2. 环境变量

模板见根目录 `.env.example`（复制为 `.env` 后填写，`.env` 已被 `.gitignore` 忽略）。

| 变量 | 说明 | 本地取值 |
| --- | --- | --- |
| `DB_URL` | JDBC 连接串 | `jdbc:mysql://localhost:3306/devos?...&serverTimezone=Asia/Shanghai` |
| `DB_USER` | 数据库账号 | `root`（假定） |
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

## 4. 启动命令（P1 代码落地后生效，当前尚未验证）

后端：

```bash
export PATH="/d/apache-maven-3.9.16/bin:$PATH"
cd backend
mvn spring-boot:run
# 健康检查：GET http://localhost:8080/api/health
```

前端：

```bash
cd frontend
npm install
npm run dev
# 默认 http://localhost:5173，/api 代理到 http://localhost:8080
```

## 5. 说明

- 时间约定：数据库 `DATETIME` 按东八区存储，响应 `timestamp` 格式 `yyyy-MM-dd HH:mm:ss`（UTC+8）。
- 主键为 19 位雪花 ID，JSON 中统一以字符串传输，避免 JS 精度丢失。
- Maven 当前不在 PATH，执行前需临时 `export PATH`（或改用 `D:/apache-maven-3.9.16/bin/mvn`）。
