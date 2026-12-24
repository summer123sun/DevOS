-- =============================================================================
-- DevOS 数据库初始化脚本
-- 依据：DevOS-03-数据库设计文档 V1.0（2026-12-23 修订版）
-- 数据库：MySQL 8.0（InnoDB / utf8mb4 / utf8mb4_0900_ai_ci / 东八区）
-- 共 19 张业务表：账户域 2、项目域 3、知识资产域 8、记忆域 2、AI 域 2、成长域 2
--
-- 注意：本脚本含 DROP TABLE，仅用于本地初始化/重建，正式环境不得直接重跑。
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 < database/schema.sql
-- =============================================================================

CREATE DATABASE IF NOT EXISTS `devos`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `devos`;

SET NAMES utf8mb4;

-- 先按“子表 → 父表”顺序清理，保证脚本可重复执行
DROP TABLE IF EXISTS `learning_record`;
DROP TABLE IF EXISTS `learning_goal`;
DROP TABLE IF EXISTS `ai_message`;
DROP TABLE IF EXISTS `ai_conversation`;
DROP TABLE IF EXISTS `memory_link`;
DROP TABLE IF EXISTS `memory_item`;
DROP TABLE IF EXISTS `bug_solution`;
DROP TABLE IF EXISTS `bug_record`;
DROP TABLE IF EXISTS `snippet_tag`;
DROP TABLE IF EXISTS `code_snippet`;
DROP TABLE IF EXISTS `knowledge_tag`;
DROP TABLE IF EXISTS `knowledge_item`;
DROP TABLE IF EXISTS `tag`;
DROP TABLE IF EXISTS `knowledge_category`;
DROP TABLE IF EXISTS `project_event`;
DROP TABLE IF EXISTS `project_task`;
DROP TABLE IF EXISTS `project`;
DROP TABLE IF EXISTS `user_setting`;
DROP TABLE IF EXISTS `user`;

-- -----------------------------------------------------------------------------
-- 1. 账户域
-- -----------------------------------------------------------------------------

CREATE TABLE `user` (
  `id`            BIGINT       NOT NULL                COMMENT '用户主键（雪花 ID）',
  `username`      VARCHAR(50)  NOT NULL                COMMENT '登录用户名，4～20 位字母数字下划线',
  `email`         VARCHAR(120) NOT NULL                COMMENT '登录邮箱',
  `password_hash` VARCHAR(100) NOT NULL                COMMENT 'BCrypt 哈希值，不存明文',
  `nickname`      VARCHAR(50)  DEFAULT NULL            COMMENT '显示昵称，默认取用户名',
  `avatar_url`    VARCHAR(255) DEFAULT NULL            COMMENT '头像地址',
  `bio`           VARCHAR(255) DEFAULT NULL            COMMENT '个人简介',
  `role`          TINYINT      NOT NULL DEFAULT 0      COMMENT '角色：0 个人开发者（USER），1 管理员（ADMIN）',
  `status`        TINYINT      NOT NULL DEFAULT 0      COMMENT '状态：0 正常，1 禁用',
  `last_login_at` DATETIME     DEFAULT NULL            COMMENT '最近登录时间',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`),
  UNIQUE KEY `uk_user_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

CREATE TABLE `user_setting` (
  `id`          BIGINT      NOT NULL                COMMENT '主键',
  `user_id`     BIGINT      NOT NULL                COMMENT '所属用户，一对一',
  `theme`       VARCHAR(20) DEFAULT 'light'         COMMENT '主题：light / dark',
  `editor_mode` VARCHAR(20) DEFAULT 'split'         COMMENT '编辑器模式：split / preview / edit',
  `page_size`   INT         DEFAULT 10              COMMENT '列表每页条数，取值 10/20/50',
  `ai_enabled`  TINYINT     DEFAULT 1               COMMENT '是否启用 AI 助手：0 否，1 是',
  `created_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_setting_user` (`user_id`),
  CONSTRAINT `fk_user_setting_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户偏好表（注册时同步创建默认记录）';

-- -----------------------------------------------------------------------------
-- 2. 项目域
-- -----------------------------------------------------------------------------

CREATE TABLE `project` (
  `id`             BIGINT       NOT NULL                COMMENT '项目主键',
  `user_id`        BIGINT       NOT NULL                COMMENT '归属用户',
  `name`           VARCHAR(100) NOT NULL                COMMENT '项目名称，同一用户下唯一',
  `description`    TEXT         DEFAULT NULL            COMMENT '项目说明',
  `tech_stack`     VARCHAR(200) DEFAULT NULL            COMMENT '技术栈，逗号分隔，如 Vue3,Spring Boot,MySQL',
  `status`         TINYINT      NOT NULL DEFAULT 0      COMMENT '状态：0 规划中，1 进行中，2 维护中，3 已归档',
  `repo_url`       VARCHAR(255) DEFAULT NULL            COMMENT '代码仓库地址（可选）',
  `start_date`     DATE         DEFAULT NULL            COMMENT '开始日期',
  `archived_at`    DATETIME     DEFAULT NULL            COMMENT '归档时间，status=3 时写入',
  `last_active_at` DATETIME     DEFAULT NULL            COMMENT '最近活动时间，关联内容变化时刷新',
  `created_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version`        INT          NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
  `deleted`        TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除标记',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_project_user_name` (`user_id`, `name`, `deleted`),
  KEY `idx_project_user_status` (`user_id`, `status`, `last_active_at`),
  CONSTRAINT `fk_project_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='项目表';

CREATE TABLE `project_task` (
  `id`          BIGINT       NOT NULL                COMMENT '任务主键',
  `project_id`  BIGINT       NOT NULL                COMMENT '所属项目',
  `user_id`     BIGINT       NOT NULL                COMMENT '归属用户（冗余，便于隔离查询）',
  `title`       VARCHAR(120) NOT NULL                COMMENT '任务标题',
  `description` TEXT         DEFAULT NULL            COMMENT '任务描述',
  `priority`    TINYINT      NOT NULL DEFAULT 1      COMMENT '优先级：0 低，1 中，2 高，3 紧急',
  `status`      TINYINT      NOT NULL DEFAULT 0      COMMENT '状态：0 待办，1 进行中，2 已完成，3 已取消',
  `due_date`    DATE         DEFAULT NULL            COMMENT '截止日期',
  `finished_at` DATETIME     DEFAULT NULL            COMMENT '完成时间，status=2 时写入',
  `sort_no`     INT          DEFAULT 0               COMMENT '排序号，越小越靠前',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version`     INT          NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
  `deleted`     TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除标记',
  PRIMARY KEY (`id`),
  KEY `idx_task_project_status` (`project_id`, `status`, `priority`),
  KEY `idx_task_due` (`user_id`, `due_date`),
  CONSTRAINT `fk_task_project` FOREIGN KEY (`project_id`) REFERENCES `project` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='项目任务表';

CREATE TABLE `project_event` (
  `id`         BIGINT       NOT NULL                COMMENT '日志主键',
  `project_id` BIGINT       NOT NULL                COMMENT '所属项目',
  `user_id`    BIGINT       NOT NULL                COMMENT '归属用户',
  `event_type` TINYINT      NOT NULL                COMMENT '事件类型：0 手工记录，1 任务变更，2 内容关联，3 状态流转',
  `title`      VARCHAR(120) NOT NULL                COMMENT '事件标题',
  `content`    TEXT         DEFAULT NULL            COMMENT '事件内容',
  `ref_type`   TINYINT      DEFAULT NULL            COMMENT '关联对象类型：1 知识，2 代码，3 Bug，4 任务',
  `ref_id`     BIGINT       DEFAULT NULL            COMMENT '关联对象主键',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_event_project` (`project_id`, `created_at`),
  CONSTRAINT `fk_event_project` FOREIGN KEY (`project_id`) REFERENCES `project` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='项目开发日志表（追加写）';

-- -----------------------------------------------------------------------------
-- 3. 知识资产域
-- -----------------------------------------------------------------------------

CREATE TABLE `knowledge_category` (
  `id`         BIGINT      NOT NULL             COMMENT '分类主键',
  `user_id`    BIGINT      NOT NULL             COMMENT '归属用户',
  `parent_id`  BIGINT      NOT NULL DEFAULT 0   COMMENT '父分类，0 表示顶级（实施建议：由可空改为 NOT NULL DEFAULT 0，配合唯一索引）',
  `name`       VARCHAR(50) NOT NULL             COMMENT '分类名称，同一父级下唯一',
  `sort_no`    INT         DEFAULT 0            COMMENT '排序号',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_knowledge_category_parent_name` (`user_id`, `parent_id`, `name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='知识分类表（树形，最多三层）';

CREATE TABLE `tag` (
  `id`         BIGINT      NOT NULL             COMMENT '标签主键',
  `user_id`    BIGINT      NOT NULL             COMMENT '归属用户',
  `name`       VARCHAR(30) NOT NULL             COMMENT '标签名，同一用户下唯一',
  `color`      VARCHAR(20) DEFAULT '#2B5797'    COMMENT '标签颜色，前端渲染用',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_user_name` (`user_id`, `name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标签表（知识与代码共用）';

CREATE TABLE `knowledge_item` (
  `id`           BIGINT       NOT NULL                COMMENT '条目主键',
  `user_id`      BIGINT       NOT NULL                COMMENT '归属用户',
  `category_id`  BIGINT       DEFAULT NULL            COMMENT '所属分类',
  `project_id`   BIGINT       DEFAULT NULL            COMMENT '关联项目（可空）',
  `title`        VARCHAR(200) NOT NULL                COMMENT '条目标题（业务规则：不超过 120 字，由应用层校验）',
  `content`      MEDIUMTEXT   DEFAULT NULL            COMMENT 'Markdown 正文',
  `summary`      VARCHAR(300) DEFAULT NULL            COMMENT '摘要，保存时自动截取正文前 300 字',
  `keywords`     VARCHAR(255) DEFAULT NULL            COMMENT '关键词，逗号分隔，供索引拼接',
  `status`       TINYINT      NOT NULL DEFAULT 0      COMMENT '状态：0 草稿，1 已发布，2 已归档',
  `source_type`  TINYINT      DEFAULT NULL            COMMENT '来源：1 手工创建，2 由 AI 问答保存，3 由 Bug 转化',
  `source_id`    BIGINT       DEFAULT NULL            COMMENT '来源对象主键',
  `view_count`   INT          NOT NULL DEFAULT 0      COMMENT '浏览次数',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version`      INT          NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
  `deleted`      TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除标记',
  PRIMARY KEY (`id`),
  KEY `idx_know_user_status` (`user_id`, `status`, `updated_at`),
  KEY `idx_know_category` (`category_id`),
  KEY `idx_know_title` (`title`),
  CONSTRAINT `fk_knowledge_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_knowledge_category` FOREIGN KEY (`category_id`) REFERENCES `knowledge_category` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_knowledge_project` FOREIGN KEY (`project_id`) REFERENCES `project` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='知识条目表';

CREATE TABLE `knowledge_tag` (
  `knowledge_id` BIGINT   NOT NULL             COMMENT '知识条目',
  `tag_id`       BIGINT   NOT NULL             COMMENT '标签',
  `created_at`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '关联时间',
  PRIMARY KEY (`knowledge_id`, `tag_id`),
  KEY `idx_kt_tag` (`tag_id`),
  CONSTRAINT `fk_kt_knowledge` FOREIGN KEY (`knowledge_id`) REFERENCES `knowledge_item` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_kt_tag` FOREIGN KEY (`tag_id`) REFERENCES `tag` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='知识标签关联表';

CREATE TABLE `code_snippet` (
  `id`          BIGINT       NOT NULL                COMMENT '片段主键',
  `user_id`     BIGINT       NOT NULL                COMMENT '归属用户',
  `project_id`  BIGINT       DEFAULT NULL            COMMENT '关联项目（可空）',
  `title`       VARCHAR(150) NOT NULL                COMMENT '片段标题',
  `language`    VARCHAR(30)  NOT NULL DEFAULT 'text' COMMENT '语言：java / sql / js / ts / vue / shell / text',
  `code`        MEDIUMTEXT   NOT NULL                COMMENT '代码正文',
  `description` VARCHAR(500) DEFAULT NULL            COMMENT '用途说明',
  `copy_count`  INT          NOT NULL DEFAULT 0      COMMENT '被复制次数，用于“常用片段”排序',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version`     INT          NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
  `deleted`     TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除标记',
  PRIMARY KEY (`id`),
  KEY `idx_snippet_user_lang` (`user_id`, `language`, `updated_at`),
  CONSTRAINT `fk_snippet_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_snippet_project` FOREIGN KEY (`project_id`) REFERENCES `project` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='代码片段表';

CREATE TABLE `snippet_tag` (
  `snippet_id` BIGINT   NOT NULL             COMMENT '代码片段',
  `tag_id`     BIGINT   NOT NULL             COMMENT '标签',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '关联时间',
  PRIMARY KEY (`snippet_id`, `tag_id`),
  KEY `idx_st_tag` (`tag_id`),
  CONSTRAINT `fk_st_snippet` FOREIGN KEY (`snippet_id`) REFERENCES `code_snippet` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_st_tag` FOREIGN KEY (`tag_id`) REFERENCES `tag` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='代码标签关联表';

CREATE TABLE `bug_record` (
  `id`             BIGINT       NOT NULL             COMMENT 'Bug 主键',
  `user_id`        BIGINT       NOT NULL             COMMENT '归属用户',
  `project_id`     BIGINT       DEFAULT NULL         COMMENT '发生项目（可空）',
  `title`          VARCHAR(200) NOT NULL             COMMENT '问题标题，一句话描述现象',
  `environment`    VARCHAR(200) DEFAULT NULL         COMMENT '发生环境：系统、版本、依赖',
  `error_message`  TEXT         DEFAULT NULL         COMMENT '错误信息或堆栈',
  `reproduce_step` TEXT         DEFAULT NULL         COMMENT '复现步骤',
  `status`         TINYINT      NOT NULL DEFAULT 0   COMMENT '状态：0 待处理，1 排查中，2 已解决，3 已关闭',
  `happened_at`    DATETIME     DEFAULT NULL         COMMENT '发生时间',
  `resolved_at`    DATETIME     DEFAULT NULL         COMMENT '解决时间，status=2 时写入',
  `created_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登记时间',
  `updated_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version`        INT          NOT NULL DEFAULT 0   COMMENT '乐观锁版本号',
  `deleted`        TINYINT      NOT NULL DEFAULT 0   COMMENT '逻辑删除标记',
  PRIMARY KEY (`id`),
  KEY `idx_bug_user_status` (`user_id`, `status`, `happened_at`),
  CONSTRAINT `fk_bug_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_bug_project` FOREIGN KEY (`project_id`) REFERENCES `project` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Bug 记录表';

CREATE TABLE `bug_solution` (
  `id`         BIGINT       NOT NULL             COMMENT '主键',
  `bug_id`     BIGINT       NOT NULL             COMMENT '所属 Bug，一对一',
  `user_id`    BIGINT       NOT NULL             COMMENT '归属用户',
  `cause`      TEXT         DEFAULT NULL         COMMENT '根本原因分析',
  `solution`   TEXT         DEFAULT NULL         COMMENT '解决步骤与验证方式',
  `ref_url`    VARCHAR(255) DEFAULT NULL         COMMENT '参考链接（可选）',
  `verified`   TINYINT      NOT NULL DEFAULT 0   COMMENT '是否已验证：0 否，1 是',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_bug_solution_bug` (`bug_id`),
  CONSTRAINT `fk_solution_bug` FOREIGN KEY (`bug_id`) REFERENCES `bug_record` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Bug 解决方案表（1:1）';

-- -----------------------------------------------------------------------------
-- 4. 记忆域（冗余索引，可重建，不设外键）
-- -----------------------------------------------------------------------------

CREATE TABLE `memory_item` (
  `id`          BIGINT       NOT NULL             COMMENT '索引主键',
  `user_id`     BIGINT       NOT NULL             COMMENT '归属用户，检索必备条件',
  `obj_type`    TINYINT      NOT NULL             COMMENT '对象类型：1 项目，2 知识，3 代码，4 Bug，5 学习记录',
  `obj_id`      BIGINT       NOT NULL             COMMENT '源对象主键',
  `title`       VARCHAR(200) NOT NULL             COMMENT '标题，检索与展示用',
  `summary`     VARCHAR(300) DEFAULT NULL         COMMENT '摘要',
  `keywords`    VARCHAR(255) DEFAULT NULL         COMMENT '关键词，逗号分隔',
  `search_text` TEXT         DEFAULT NULL         COMMENT '标题 + 摘要 + 标签 + 正文片段拼接，建全文索引',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '索引更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_memory_obj` (`user_id`, `obj_type`, `obj_id`),
  FULLTEXT KEY `ft_memory_search` (`search_text`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='统一检索索引表';

CREATE TABLE `memory_link` (
  `id`         BIGINT      NOT NULL             COMMENT '关联主键',
  `user_id`    BIGINT      NOT NULL             COMMENT '归属用户',
  `src_type`   TINYINT     NOT NULL             COMMENT '源对象类型：1 项目，2 知识，3 代码，4 Bug（多态字段）',
  `src_id`     BIGINT      NOT NULL             COMMENT '源对象主键',
  `dst_type`   TINYINT     NOT NULL             COMMENT '目标对象类型，取值同 src_type（多态字段）',
  `dst_id`     BIGINT      NOT NULL             COMMENT '目标对象主键',
  `relation`   VARCHAR(30) NOT NULL DEFAULT 'related' COMMENT '关系词：belong 属于、related 相关、solve 解决、cite 引用',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建立时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_link` (`user_id`, `src_type`, `src_id`, `dst_type`, `dst_id`, `relation`),
  KEY `idx_link_dst` (`user_id`, `dst_type`, `dst_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='业务资源关联表（knowledge_relation 按本表多态字段存储：项目/知识/代码/Bug 之间的多态关联；不用于 memory_item 之间关系）';

-- -----------------------------------------------------------------------------
-- 5. AI 域
-- -----------------------------------------------------------------------------

CREATE TABLE `ai_conversation` (
  `id`            BIGINT       NOT NULL             COMMENT '会话主键',
  `user_id`       BIGINT       NOT NULL             COMMENT '归属用户',
  `title`         VARCHAR(100) NOT NULL             COMMENT '会话标题，默认取首条提问前 30 字',
  `model`         VARCHAR(50)  DEFAULT NULL         COMMENT '使用的模型标识',
  `message_count` INT          NOT NULL DEFAULT 0   COMMENT '消息条数（含提问与回答）',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后消息时间',
  PRIMARY KEY (`id`),
  KEY `idx_conv_user_updated` (`user_id`, `updated_at`),
  CONSTRAINT `fk_conversation_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 问答会话表';

CREATE TABLE `ai_message` (
  `id`              BIGINT     NOT NULL             COMMENT '消息主键',
  `conversation_id` BIGINT     NOT NULL             COMMENT '所属会话',
  `user_id`         BIGINT     NOT NULL             COMMENT '归属用户',
  `role`            TINYINT    NOT NULL             COMMENT '角色：0 用户提问，1 模型回答',
  `content`         MEDIUMTEXT NOT NULL             COMMENT '消息正文',
  `ref_json`        JSON       DEFAULT NULL         COMMENT '引用来源列表：[{sourceType,sourceId,title,snippet,route}]',
  `token_used`      INT        DEFAULT NULL         COMMENT '本次调用消耗的令牌数（估算）',
  `created_at`      DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  PRIMARY KEY (`id`),
  KEY `idx_msg_conv` (`conversation_id`, `created_at`),
  CONSTRAINT `fk_message_conversation` FOREIGN KEY (`conversation_id`) REFERENCES `ai_conversation` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 会话消息表';

-- -----------------------------------------------------------------------------
-- 6. 成长域
-- -----------------------------------------------------------------------------

CREATE TABLE `learning_goal` (
  `id`          BIGINT       NOT NULL             COMMENT '目标主键',
  `user_id`     BIGINT       NOT NULL             COMMENT '归属用户',
  `title`       VARCHAR(100) NOT NULL             COMMENT '目标名称，如“掌握 Spring Security”',
  `description` VARCHAR(500) DEFAULT NULL         COMMENT '目标说明与验收方式',
  `target_date` DATE         DEFAULT NULL         COMMENT '目标完成日期',
  `progress`    INT          NOT NULL DEFAULT 0   COMMENT '进度百分比 0～100',
  `status`      TINYINT      NOT NULL DEFAULT 0   COMMENT '状态：0 进行中，1 已完成，2 已放弃',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_goal_user_status` (`user_id`, `status`),
  CONSTRAINT `fk_goal_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学习目标表';

CREATE TABLE `learning_record` (
  `id`          BIGINT       NOT NULL             COMMENT '记录主键',
  `user_id`     BIGINT       NOT NULL             COMMENT '归属用户',
  `goal_id`     BIGINT       DEFAULT NULL         COMMENT '所属目标（可空，表示非目标投入）',
  `content`     VARCHAR(500) NOT NULL             COMMENT '本次学习内容摘要',
  `duration_min` INT         NOT NULL DEFAULT 0   COMMENT '投入分钟数',
  `record_date` DATE         NOT NULL             COMMENT '记录日期，用于日历与统计（API 字段 studyDate）',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_record_user_date` (`user_id`, `record_date`),
  CONSTRAINT `fk_record_goal` FOREIGN KEY (`goal_id`) REFERENCES `learning_goal` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学习记录表';

-- =============================================================================
-- 实施建议补充索引（设计文档索引清单未列，但对既有接口查询路径有直接收益，待确认）：
--   memory_link.idx_link_dst        —— 项目/知识详情反查关联对象（WHERE dst_type=? AND dst_id=?）
--   ai_conversation.idx_conv_user_updated —— API-43 会话列表按 user_id 过滤、updated_at 倒序
--   learning_goal.idx_goal_user_status    —— API-36 按用户与状态查询目标
--   knowledge_category.uk_knowledge_category_parent_name —— 落实“同一父级下唯一”约束
-- 说明：knowledge_relation 为业务资源关联的逻辑名称，不设物理表，复用 memory_link。
-- =============================================================================
