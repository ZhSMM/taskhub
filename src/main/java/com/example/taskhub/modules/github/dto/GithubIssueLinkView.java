package com.example.taskhub.modules.github.dto;

import java.time.LocalDateTime;

/**
 * 任务↔Issue 关联关系的对外视图。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * <p><b>为什么不直接把 Entity 返回给前端：</b>
 * 实体里带着懒加载的 {@code task} 关联，序列化时容易触发 N+1 查询甚至
 * {@code LazyInitializationException}；而且实体字段属于内部结构，
 * 将来加字段就会意外暴露给前端。用专门的 VO 更稳。
 *
 * @param id            关联记录 ID
 * @param taskId        本地任务 ID
 * @param taskTitle     本地任务标题
 * @param taskStatus    本地任务状态
 * @param repoFullName  仓库全名
 * @param issueNumber   Issue 编号
 * @param issueState    Issue 状态
 * @param issueUrl      Issue 网页地址
 * @param syncState     同步状态
 * @param syncStateLabel 同步状态中文名
 * @param lastSyncedAt  上次同步时间
 */
public record GithubIssueLinkView(
        Long id,
        Long taskId,
        String taskTitle,
        String taskStatus,
        String repoFullName,
        Integer issueNumber,
        String issueState,
        String issueUrl,
        String syncState,
        String syncStateLabel,
        LocalDateTime lastSyncedAt) {
}
