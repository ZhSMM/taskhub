-- ============================================================================
-- TaskHub GitHub 集成模块的数据表（Flyway V3）
-- ----------------------------------------------------------------------------
-- 这张表记录「本地任务」和「GitHub Issue」的对应关系。
--
-- 【为什么单独建表，而不是在 biz_task 上加两个字段】
--   1) 模块解耦：task 模块完全不知道 GitHub 的存在，
--      将来把同步目标换成 Jira、禅道，只要换这张表的内容，task 模块一行都不用改。
--   2) 扩展空间：同步状态、上次同步时间这类「只有同步模块才需要」的字段，
--      放关联表里不会污染任务表。
--
-- 【兼容性说明】沿用 V1 的约定：这套 SQL 同时兼容 H2 和 MySQL 8，
--   * 索引用独立的 CREATE INDEX 语句
--   * 不使用 MySQL 专属的列内联 COMMENT
--
-- 注意：文件名里的 V3 是版本号，一旦发布就不能改，只能加新的 V4、V5…
-- ============================================================================

CREATE TABLE github_issue_link (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    task_id        BIGINT       NOT NULL,
    repo_full_name VARCHAR(120) NOT NULL,
    issue_number   BIGINT       NOT NULL,
    issue_state    VARCHAR(20)  NOT NULL,
    issue_url      VARCHAR(255),
    sync_state     VARCHAR(20)  NOT NULL DEFAULT 'LINKED',
    last_synced_at DATETIME,
    created_at     DATETIME     NOT NULL,
    updated_at     DATETIME     NOT NULL,
    version        BIGINT       NOT NULL DEFAULT 0,
    deleted        BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    -- 同一个仓库的同一个 Issue 只能对应一条任务，防止重复导入产生脏数据
    CONSTRAINT uk_github_link UNIQUE (repo_full_name, issue_number),
    CONSTRAINT fk_github_link_task FOREIGN KEY (task_id) REFERENCES biz_task (id)
);

CREATE INDEX idx_github_link_task ON github_issue_link (task_id);
