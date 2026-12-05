package com.example.taskhub.modules.github.entity;

import com.example.taskhub.entity.BaseEntity;
import com.example.taskhub.modules.task.entity.BizTask;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;

/**
 * 「本地任务 ↔ GitHub Issue」的关联关系，对应表 {@code github_issue_link}。
 *
 * <p>在架构中的位置：modules/github 模块的数据层。
 *
 * <p><b>为什么单独建一张关联表，而不是在 {@code biz_task} 上加两个字段：</b>
 * <ul>
 *   <li><b>模块解耦</b> —— task 模块完全不知道 GitHub 的存在，
 *       将来要把同步目标换成 Jira、禅道，只要换关联表的内容，task 模块一行都不用改。</li>
 *   <li><b>保留扩展空间</b> —— 关联表里可以放同步状态、上次同步时间这类
 *       「只有同步模块才需要」的字段，不会污染任务表。</li>
 * </ul>
 *
 * <p><b>唯一约束 {@code (repo_full_name, issue_number)}：</b>
 * 同一个仓库的同一个 Issue 只能对应一条任务，否则重复导入会产生脏数据。
 * 数据库层面加约束，比在代码里先查后插更可靠（并发下也安全）。
 */
@Entity
@Table(name = "github_issue_link",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_github_link",
                columnNames = {"repo_full_name", "issue_number"}))
@SQLRestriction("deleted = false")
public class GithubIssueLink extends BaseEntity {

    /** 对应的本地任务。 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private BizTask task;

    /** 仓库全名，形如 {@code ZhSMM/taskhub}。 */
    @Column(name = "repo_full_name", nullable = false, length = 120)
    private String repoFullName;

    /** GitHub Issue 编号。 */
    @Column(name = "issue_number", nullable = false)
    private Long issueNumber;

    /** 远端 Issue 状态：open / closed。 */
    @Column(name = "issue_state", nullable = false, length = 20)
    private String issueState;

    /** 远端 Issue 网页地址，方便前端直接跳转。 */
    @Column(name = "issue_url", length = 255)
    private String issueUrl;

    /** 同步状态。 */
    @Enumerated(EnumType.STRING)
    @Column(name = "sync_state", nullable = false, length = 20)
    private GithubSyncState syncState = GithubSyncState.LINKED;

    /** 上次成功同步的时间。 */
    @Column(name = "last_synced_at")
    private LocalDateTime lastSyncedAt;

    public BizTask getTask() {
        return task;
    }

    public void setTask(BizTask task) {
        this.task = task;
    }

    public String getRepoFullName() {
        return repoFullName;
    }

    public void setRepoFullName(String repoFullName) {
        this.repoFullName = repoFullName;
    }

    public Long getIssueNumber() {
        return issueNumber;
    }

    public void setIssueNumber(Long issueNumber) {
        this.issueNumber = issueNumber;
    }

    public String getIssueState() {
        return issueState;
    }

    public void setIssueState(String issueState) {
        this.issueState = issueState;
    }

    public String getIssueUrl() {
        return issueUrl;
    }

    public void setIssueUrl(String issueUrl) {
        this.issueUrl = issueUrl;
    }

    public GithubSyncState getSyncState() {
        return syncState;
    }

    public void setSyncState(GithubSyncState syncState) {
        this.syncState = syncState;
    }

    public LocalDateTime getLastSyncedAt() {
        return lastSyncedAt;
    }

    public void setLastSyncedAt(LocalDateTime lastSyncedAt) {
        this.lastSyncedAt = lastSyncedAt;
    }
}
