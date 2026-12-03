package com.example.taskhub.modules.task.entity;

import com.example.taskhub.entity.BaseEntity;
import com.example.taskhub.modules.user.entity.SysUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;

/**
 * 任务实体，对应数据库表 {@code biz_task}。
 *
 * <p>在架构中的位置：modules/task 模块的数据层，是整个工程里业务逻辑最重的一张表。
 *
 * <p><b>关联关系：</b>
 * <ul>
 *   <li>{@code creator} —— 创建人，多对一</li>
 *   <li>{@code assignee} —— 当前处理人，多对一，可以为空（还没指派）</li>
 * </ul>
 * 多对一用 {@code @ManyToOne} + {@code @JoinColumn}，不要在实体里存 {@code creatorId} 这种裸 ID——
 * 存关联对象才能方便地拿到对方的昵称等字段。
 */
@Entity
@Table(name = "biz_task", indexes = {
        // 复合索引：最高频的查询是「我负责的、状态为进行中的任务」
        @Index(name = "idx_task_assignee_status", columnList = "assignee_id,status")
})
@SQLRestriction("deleted = false")
public class BizTask extends BaseEntity {

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "content", length = 2000)
    private String content;

    /** 任务状态。 */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TaskStatus status = TaskStatus.TODO;

    /** 优先级。 */
    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private TaskPriority priority = TaskPriority.MEDIUM;

    /** 创建人。 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id")
    private SysUser creator;

    /** 当前处理人，可以为空。 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private SysUser assignee;

    /** 截止时间。 */
    @Column(name = "due_at")
    private LocalDateTime dueAt;

    /** 完成时间：状态变成 DONE 时自动填。 */
    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public void setPriority(TaskPriority priority) {
        this.priority = priority;
    }

    public SysUser getCreator() {
        return creator;
    }

    public void setCreator(SysUser creator) {
        this.creator = creator;
    }

    public SysUser getAssignee() {
        return assignee;
    }

    public void setAssignee(SysUser assignee) {
        this.assignee = assignee;
    }

    public LocalDateTime getDueAt() {
        return dueAt;
    }

    public void setDueAt(LocalDateTime dueAt) {
        this.dueAt = dueAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }
}
