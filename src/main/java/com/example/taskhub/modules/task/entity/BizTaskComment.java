package com.example.taskhub.modules.task.entity;

import com.example.taskhub.entity.BaseEntity;
import com.example.taskhub.modules.user.entity.SysUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLRestriction;

/**
 * 任务评论实体，对应数据库表 {@code biz_task_comment}。
 *
 * <p>在架构中的位置：modules/task 模块的数据层。
 *
 * <p>评论和任务是一对多：一个任务可以有多条评论。
 */
@Entity
@Table(name = "biz_task_comment")
@SQLRestriction("deleted = false")
public class BizTaskComment extends BaseEntity {

    /** 所属任务。 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private BizTask task;

    /** 评论人。 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private SysUser user;

    @Column(name = "content", nullable = false, length = 1000)
    private String content;

    public BizTask getTask() {
        return task;
    }

    public void setTask(BizTask task) {
        this.task = task;
    }

    public SysUser getUser() {
        return user;
    }

    public void setUser(SysUser user) {
        this.user = user;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
