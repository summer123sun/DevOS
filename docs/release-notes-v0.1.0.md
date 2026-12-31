# DevOS v0.1.0 发布说明

发布日期：2026-12-31　分支：`main`（tag `v0.1.0`）　基线：需求 V1.1 / 设计 V1.0 / 数据库 V1.0（19 表）/ 界面原型 V1.0

## 一、本版包含

- **M1 账户与认证**：注册、登录、资料、改密、偏好设置（`/api/user/settings`），密码 BCrypt，JWT 2 小时有效期。
- **M2 项目管理**：项目 / 任务 / 开发日志，状态机 + 乐观锁，项目软删改名 `原名#del#{id}`，概览统计与关联数量一致。
- **M3 技术知识库**：知识 CRUD、分类树（最多三层）、标签库、状态（草稿 / 发布 / 归档）、受限 Markdown 渲染、条目与项目关联。
- **M4 代码资产库**：片段 CRUD、语言与标签筛选、复制计数、详情含完整代码。
- **M5 Bug 经验实验室**：登记、原因与解决方案（1:1 upsert）、状态单向相邻流转、相似历史问题推荐（ngram）。
- **M6 开发者记忆引擎**：全局检索（按类型分组、标题×3/关键词×2/正文×1、`<mark>` 高亮、单字降级 LIKE、草稿不参与、归档需 `includeArchived`）、内容关联多态表、索引可重建。
- **M7 AI 助手**：SSE 流式（`meta`/`delta`/`done`/`error`）、会话管理、总结、保存为草稿、限流、Mock 模式（资料不足不调用模型、`#mock-timeout` 演示 50301）。
- **M8 工作台与成长**：统计聚合、学习目标与学习记录（每条 +10%）、JSON 导出（不含口令哈希 / user_id / 令牌）、管理员统计与索引重建接口。
- **前端**：Aurora 玻璃主题全站统一、8 项交互动效、记忆图谱页（`/memory-graph`）、公共组件四件套（MarkdownPreview / TagSelector / EmptyState / Pagination）。
- **交付**：Docker 全栈部署（MySQL 8 + 后端 + 前端 Nginx）、AC-01～AC-09 验收记录、演示动线脚本、答辩 PPT 大纲。

## 二、接口与数据

- 接口：API-01～API-48 与补充接口（G-01～G-11），统一响应 `{code, message, data, traceId, timestamp}`，错误码 0/40001/40101/40301/40401/40901/42901/50001/50301。
- 数据：19 张表不变，列名不变；`knowledge_relation` 以 `memory_link` 多态字段落地；`knowledge_item.project_id` 与 `memory_link` 双写保持一致。

## 三、测试结论

| 项 | 结果 |
| --- | --- |
| 后端单元测试 | 6/6 通过 |
| M2/M6/M7/M8 冒烟（`smoke_m2_m8.py`） | 109/109 通过 |
| 关联双写冒烟（`smoke_link_sync.py`） | 13/13 通过 |
| M3/M4/M5 与 AC-06/API-28 冒烟（`smoke_m3_m5.py`） | 157/157 通过 |
| 前端构建（`vue-tsc --noEmit && vite build`） | 通过 |
| Docker 全栈实跑 | 三容器 healthy，Nginx 代理与 SSE 正常（首事件 0.136s） |
| 验收 | AC-01～AC-09 接口级全部通过；页面级证据见 `docs/acceptance.md` §2.10 |

## 四、已知问题与限制

1. AI 为 Mock 模式（`AI_PROVIDER=mock`），未接真实模型；真实模型按 openai-compatible 接口预留，密钥走环境变量。
2. 中文全文检索基于 MySQL 8 `WITH PARSER ngram`，单字词不支持（降级 LIKE），演示需用 ≥2 字词；MariaDB 10.4 不兼容，需 MySQL 8。
3. 容器内 Maven 直连中央仓库较慢，后端镜像默认改用阿里云镜像，并提供 `deploy/docker-compose.prebuilt.yml` 快速构建路径。
4. AC-01/AC-02 与 AC-07/AC-08 的页面截图仍待补（接口级证据齐备，不影响功能结论）。
5. 多标签页并发编辑同一知识条目会触发乐观锁冲突（40901），需刷新后重试。

## 五、部署与演示

```bash
# 全栈（Docker）
cp deploy/.env.example deploy/.env      # 填 MYSQL_ROOT_PASSWORD、JWT_SECRET
docker compose -f deploy/docker-compose.yml up -d --build
# 访问 http://localhost:8088
```

```bash
# 本地
cd backend && mvn -q -DskipTests package && JWT_SECRET="$(openssl rand -hex 32)" java -jar target/devos-backend-0.1.0.jar
cd frontend && npm install && npm run dev   # http://localhost:5173
```

演示账号：`admin / Admin@123456`（管理员）、`demo / Demo@123456`（普通用户）。演示前管理员调用一次 `POST /api/admin/index/rebuild`。
