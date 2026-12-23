-- =============================================================================
-- DevOS 初始数据脚本（演示账号 + 演示数据）
-- 状态：已可用（2026-12-24 补齐，依据 docs/plan.md Q8 / AC-01～AC-09 演示需要）
--
-- 说明：
--   1. 在 schema.sql 之后执行；全部使用 INSERT IGNORE，可重复执行。
--   2. 演示账号（密码为开发演示用途，非生产口令）：
--        - admin / Admin@123456  role=1（管理员，可访问 /api/admin/**）
--        - demo  / Demo@123456   role=0（普通用户，自带演示项目/知识/片段/Bug/学习目标）
--   3. 执行后由管理员调用一次 POST /api/admin/index/rebuild 重建 memory_item 全文索引
--      （演示数据不直接写索引表，保证索引与业务表一致且可重建）。
--   4. 执行：mysql -uroot -p --default-character-set=utf8mb4 < database/seed.sql
-- =============================================================================

USE `devos`;
SET NAMES utf8mb4;

-- -----------------------------------------------------------------------------
-- 1. 账号与偏好
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO `user` (id, username, email, password_hash, nickname, avatar_url, bio, role, status, created_at, updated_at) VALUES
(2135775470548226050, 'admin', 'admin@devos.local', '$2a$10$ElE/bQ64c43oSgcUjyP1tOrlmMHgNCtLR8lntSAwYiSfPYW1WfSmu', '管理员', NULL, 'DevOS 管理员账号', 1, 0, '2026-12-24 00:32:07', '2026-12-24 00:32:07'),
(2135775470942490625, 'demo',  'demo@devos.local',  '$2a$10$zHC64ntiP2v0ee07sh3J8O7tfXlW.IMUHK.NyNCGDL/FH.CQ.WeoS', '演示用户', NULL, 'DevOS 演示账号', 0, 0, '2026-12-24 00:32:07', '2026-12-24 00:32:07');

INSERT IGNORE INTO `user_setting` (id, user_id, theme, editor_mode, page_size, ai_enabled, created_at, updated_at) VALUES
(2135775470548226051, 2135775470548226050, 'light', 'split', 10, 1, '2026-12-24 00:32:07', '2026-12-24 00:32:07'),
(2135775470942490626, 2135775470942490625, 'light', 'split', 10, 1, '2026-12-24 00:32:07', '2026-12-24 00:32:07');

-- -----------------------------------------------------------------------------
-- 2. 演示数据（归属 demo 账号 2135775470942490625）
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO `project` (id, user_id, name, description, tech_stack, status, repo_url, start_date, archived_at, last_active_at, created_at, updated_at, version, deleted) VALUES
(1900000000000000001, 2135775470942490625, 'DevOS 个人知识工作台', '毕业课程设计：面向个人开发者的 AI 原生知识管理与开发工作台，覆盖项目、知识、代码、Bug、检索、AI 问答与成长记录。', 'Vue3,Spring Boot,MySQL,Redis', 1, 'https://github.com/summer123sun/DevOS', '2026-11-20', NULL, '2026-12-23 21:30:00', '2026-11-20 09:00:00', '2026-12-23 21:30:00', 2, 0),
(1900000000000000002, 2135775470942490625, 'Redis 缓存实战笔记', '整理缓存穿透、击穿、雪崩的成因与治理方案，配合演示 Bug 排查与知识沉淀流程。', 'Redis,Spring Boot', 2, NULL, '2026-10-08', NULL, '2026-12-22 20:10:00', '2026-10-08 09:00:00', '2026-12-22 20:10:00', 1, 0);

INSERT IGNORE INTO `project_task` (id, project_id, user_id, title, description, priority, status, due_date, finished_at, sort_no, created_at, updated_at, version, deleted) VALUES
(1900000000000000011, 1900000000000000001, 2135775470942490625, '完成全局检索前后端联调', '验证分组结果、关键词高亮与跨用户隔离。', 3, 1, '2026-12-28', NULL, 1, '2026-12-20 10:00:00', '2026-12-23 21:30:00', 1, 0),
(1900000000000000012, 1900000000000000001, 2135775470942490625, '补充 AI 问答降级场景测试', '覆盖资料不足与 #mock-timeout 两种降级。', 2, 0, '2026-12-30', NULL, 2, '2026-12-21 10:00:00', '2026-12-21 10:00:00', 0, 0),
(1900000000000000013, 1900000000000000001, 2135775470942490625, '初始化项目仓库与分支规范', '建立 main/dev 与功能分支，约定提交信息格式。', 1, 2, '2026-12-01', '2026-12-01 10:00:00', 3, '2026-11-20 09:30:00', '2026-12-01 10:00:00', 0, 0);

INSERT IGNORE INTO `project_event` (id, project_id, user_id, event_type, title, content, ref_type, ref_id, created_at, updated_at) VALUES
(1900000000000000021, 1900000000000000001, 2135775470942490625, 0, '项目启动会', '确定三人分工、接口契约与 19 张表结构，约定 Mock 模式完成 AI 问答演示。', NULL, NULL, '2026-11-20 09:10:00', '2026-11-20 09:10:00'),
(1900000000000000022, 1900000000000000001, 2135775470942490625, 0, '完成 M1 账户模块联调', '注册、登录、资料、改密与偏好设置接口冒烟全部通过。', NULL, NULL, '2026-12-23 21:30:00', '2026-12-23 21:30:00');

INSERT IGNORE INTO `knowledge_item` (id, user_id, category_id, project_id, title, content, summary, keywords, status, source_type, source_id, view_count, created_at, updated_at, version, deleted) VALUES
(1900000000000000031, 2135775470942490625, NULL, 1900000000000000001, 'Spring Security + JWT 无状态鉴权要点', '无状态鉴权流程：登录签发 JWT，前端在 Authorization 头携带 Bearer 令牌，后端过滤器解析并写入 SecurityContext。\n\n要点：1. 密钥不少于 32 字节；2. 密码使用 BCrypt 存储；3. 业务异常统一返回 40101 与 40301；4. 所有资源查询都带 user_id 归属条件。', '无状态鉴权流程：登录签发 JWT，前端在 Authorization 头携带 Bearer 令牌，后端过滤器解析并写入 SecurityContext。', 'Spring Security,JWT,鉴权', 1, 1, NULL, 12, '2026-12-18 15:00:00', '2026-12-22 16:00:00', 0, 0),
(1900000000000000032, 2135775470942490625, NULL, 1900000000000000002, 'Redis 缓存穿透、击穿与雪崩的区别', '缓存穿透：查询不存在的数据，请求直达数据库，可用布隆过滤器与空值短 TTL 缓存治理。\n缓存击穿：热点 Key 过期瞬间大量请求打到数据库，可用互斥锁或逻辑过期。\n缓存雪崩：大量 Key 同时过期或 Redis 宕机，可用随机过期时间与多级缓存。', '缓存穿透用布隆过滤器与空值缓存，缓存击穿用互斥锁，缓存雪崩用随机 TTL 与多级缓存。', 'Redis,缓存穿透,缓存雪崩', 1, 1, NULL, 8, '2026-12-15 11:00:00', '2026-12-22 20:10:00', 0, 0),
(1900000000000000033, 2135775470942490625, NULL, NULL, '待整理：MySQL 执行计划字段说明', 'type 列：system、const、eq_ref、ref、range、index、all，性能依次下降。key 列表示实际使用的索引，rows 表示预估扫描行数，Extra 列关注 Using index、Using filesort 与 Using temporary。', 'type 列与 key 列的含义，以及 Extra 中 Using filesort 与 Using temporary 的关注点。', 'MySQL,执行计划,索引', 0, 2, NULL, 0, '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0, 0);

INSERT IGNORE INTO `code_snippet` (id, user_id, project_id, title, language, code, description, copy_count, created_at, updated_at, version, deleted) VALUES
(1900000000000000041, 2135775470942490625, 1900000000000000001, 'JWT 认证过滤器骨架', 'java', 'public class JwtAuthenticationFilter extends OncePerRequestFilter {\n    @Override\n    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) {\n        // 解析 Authorization: Bearer 令牌，写入 SecurityContext\n    }\n}', 'Spring Security 中解析 JWT 并写入 SecurityContext 的过滤器骨架。', 5, '2026-12-16 14:00:00', '2026-12-20 14:00:00', 0, 0),
(1900000000000000042, 2135775470942490625, 1900000000000000001, 'MySQL 全文检索 ngram 建表片段', 'sql', 'ALTER TABLE memory_item ADD FULLTEXT KEY ft_memory_search (search_text) WITH PARSER ngram;\n-- ngram_token_size=2，中文按二元组切分', '为检索表补充 ngram 全文索引的 SQL 片段。', 2, '2026-12-19 10:00:00', '2026-12-19 10:00:00', 0, 0);

INSERT IGNORE INTO `bug_record` (id, user_id, project_id, title, environment, error_message, reproduce_step, status, happened_at, resolved_at, created_at, updated_at, version, deleted) VALUES
(1900000000000000051, 2135775470942490625, 1900000000000000002, 'Redis 连接超时导致缓存穿透误判', 'Windows 11 / JDK 21 / Redis 7', 'RedisConnectionFailureException: Unable to connect to Redis', '本地启动应用后访问缓存接口，未先启动 Redis 服务时必现。', 2, '2026-12-15 10:00:00', '2026-12-15 11:30:00', '2026-12-15 10:00:00', '2026-12-15 11:30:00', 0, 0);

INSERT IGNORE INTO `bug_solution` (id, bug_id, user_id, cause, solution, ref_url, verified, created_at, updated_at) VALUES
(1900000000000000052, 1900000000000000051, 2135775470942490625, 'Redis 服务未启动，连接池获取连接超时。', '启动 Redis 服务并配置连接超时为 3 秒，连接失败时降级为本地缓存并记录告警日志。', NULL, 1, '2026-12-15 11:30:00', '2026-12-15 11:30:00');

INSERT IGNORE INTO `learning_goal` (id, user_id, title, description, target_date, progress, status, created_at, updated_at) VALUES
(1900000000000000061, 2135775470942490625, '掌握 Spring Security 鉴权流程', '能独立完成 JWT 登录鉴权与接口权限控制', '2027-01-10', 60, 0, '2026-12-10 09:00:00', '2026-12-22 21:00:00'),
(1900000000000000062, 2135775470942490625, '熟悉 MySQL 索引优化', '掌握 B+ 树索引与执行计划分析', '2027-01-25', 100, 1, '2026-12-01 09:00:00', '2026-12-23 20:00:00');

INSERT IGNORE INTO `learning_record` (id, user_id, goal_id, content, duration_min, record_date, created_at, updated_at) VALUES
(1900000000000000071, 2135775470942490625, 1900000000000000061, '阅读 Spring Security 官方文档，理解过滤器链执行顺序', 45, '2026-12-18', '2026-12-18 21:00:00', '2026-12-18 21:00:00'),
(1900000000000000072, 2135775470942490625, 1900000000000000061, '手写 JWT 认证过滤器并完成登录鉴权联调', 60, '2026-12-22', '2026-12-22 21:00:00', '2026-12-22 21:00:00'),
(1900000000000000073, 2135775470942490625, 1900000000000000062, '用 EXPLAIN 分析全文索引执行计划', 30, '2026-12-23', '2026-12-23 20:00:00', '2026-12-23 20:00:00'),
(1900000000000000074, 2135775470942490625, NULL, '整理答辩演示脚本与演示账号数据', 20, '2026-12-23', '2026-12-23 22:00:00', '2026-12-23 22:00:00');

INSERT IGNORE INTO `memory_link` (id, user_id, src_type, src_id, dst_type, dst_id, relation, created_at) VALUES
(1900000000000000081, 2135775470942490625, 2, 1900000000000000031, 1, 1900000000000000001, 'belong', '2026-12-22 16:05:00'),
(1900000000000000082, 2135775470942490625, 4, 1900000000000000051, 2, 1900000000000000032, 'cite', '2026-12-22 20:15:00');
