-- ============================================================================
-- TaskHub 数据库初始化脚本（Flyway V1）
-- ----------------------------------------------------------------------------
-- 什么是 Flyway：把建表/改表 SQL 写成「V1__xxx.sql」「V2__xxx.sql」这样的版本化文件，
-- 启动时自动按顺序执行。好处：
--   1) 环境一致（开发/测试/生产执行同一套脚本）
--   2) 可追溯（谁在什么时候建了什么表）
--   3) 可重复部署（脚本只跑一次，执行记录在 flyway_schema_history 表里）
--
-- 【兼容性说明】这套 SQL 同时兼容 H2（开发用）和 MySQL 8（生产用），所以：
--   * 不写 MySQL 专属的列内联 COMMENT（那是 MySQL 语法，H2 不认）
--   * 索引用独立的 CREATE INDEX 语句（H2 不支持 CONSTRAINT xxx INDEX (...) 写法）
--   * 不给 status / priority / result 这些非保留字加反引号，两边都能用
--
-- 注意：文件名里的 V1 是版本号，一旦发布就不能改，只能加新的 V2、V3…
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 用户表
-- ---------------------------------------------------------------------------
CREATE TABLE sys_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    nickname      VARCHAR(50),
    email         VARCHAR(100),
    phone         VARCHAR(20),
    status        INT          NOT NULL DEFAULT 1,
    last_login_at DATETIME,
    created_at    DATETIME     NOT NULL,
    updated_at    DATETIME     NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0,
    deleted       BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT uk_sys_user_username UNIQUE (username)
);

-- ---------------------------------------------------------------------------
-- 角色表
-- ---------------------------------------------------------------------------
CREATE TABLE sys_role (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        VARCHAR(50)  NOT NULL,
    name        VARCHAR(50)  NOT NULL,
    description VARCHAR(200),
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT uk_sys_role_code UNIQUE (code)
);

-- ---------------------------------------------------------------------------
-- 用户-角色关联表（多对多中间表）
-- ---------------------------------------------------------------------------
CREATE TABLE sys_user_role (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role (id)
);

-- ---------------------------------------------------------------------------
-- 任务表
-- ---------------------------------------------------------------------------
CREATE TABLE biz_task (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    title       VARCHAR(200) NOT NULL,
    content     VARCHAR(2000),
    status      VARCHAR(20)  NOT NULL,
    priority    VARCHAR(20)  NOT NULL,
    creator_id  BIGINT,
    assignee_id BIGINT,
    due_at      DATETIME,
    finished_at DATETIME,
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT fk_task_creator FOREIGN KEY (creator_id) REFERENCES sys_user (id),
    CONSTRAINT fk_task_assignee FOREIGN KEY (assignee_id) REFERENCES sys_user (id)
);

-- 最高频查询是「我负责的、某状态的任务」，建复合索引
CREATE INDEX idx_task_assignee_status ON biz_task (assignee_id, status);

-- ---------------------------------------------------------------------------
-- 任务评论表
-- ---------------------------------------------------------------------------
CREATE TABLE biz_task_comment (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    task_id    BIGINT        NOT NULL,
    user_id    BIGINT        NOT NULL,
    content    VARCHAR(1000) NOT NULL,
    created_at DATETIME      NOT NULL,
    updated_at DATETIME      NOT NULL,
    version    BIGINT        NOT NULL DEFAULT 0,
    deleted    BOOLEAN       NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT fk_comment_task FOREIGN KEY (task_id) REFERENCES biz_task (id),
    CONSTRAINT fk_comment_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
);

-- ---------------------------------------------------------------------------
-- 操作日志表
-- ---------------------------------------------------------------------------
CREATE TABLE sys_audit_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT,
    username    VARCHAR(50),
    module      VARCHAR(50),
    operation   VARCHAR(100),
    method      VARCHAR(10),
    uri         VARCHAR(255),
    params      VARCHAR(2000),
    ip          VARCHAR(64),
    result      VARCHAR(20),
    duration_ms BIGINT,
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id)
);

CREATE INDEX idx_audit_created_at ON sys_audit_log (created_at);
CREATE INDEX idx_audit_username ON sys_audit_log (username);
