package com.example.taskhub.modules.github.dto;

import java.time.LocalDateTime;

/**
 * 本地任务与远端 Issue 的一条差异。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * <p><b>同步的三种结局：</b>
 * <ul>
 *   <li>{@code LOCAL_AHEAD} —— 本地改了、远端还没同步（该 push）</li>
 *   <li>{@code REMOTE_AHEAD} —— 远端改了、本地还没同步（该 pull）</li>
 *   <li>{@code CONFLICT} —— 两边都改了（得人工决定）</li>
 * </ul>
 * 判断依据是「最后同步时间」和「各自内容的更新时间」谁更新。
 *
 * @param taskId          任务 ID
 * @param taskTitle       本地任务标题
 * @param taskStatus      本地任务状态
 * @param issueNumber     Issue 编号
 * @param issueTitle      远端 Issue 标题
 * @param issueState      远端 Issue 状态（open / closed）
 * @param issueUrl        Issue 网页地址
 * @param differenceType  差异类型：LOCAL_AHEAD / REMOTE_AHEAD / CONFLICT / IN_SYNC
 * @param localUpdatedAt  本地最后更新时间
 * @param remoteUpdatedAt 远端最后更新时间
 * @param lastSyncedAt    上次同步时间
 */
public record GithubSyncDiffItem(
        Long taskId,
        String taskTitle,
        String taskStatus,
        Integer issueNumber,
        String issueTitle,
        String issueState,
        String issueUrl,
        String differenceType,
        LocalDateTime localUpdatedAt,
        java.time.Instant remoteUpdatedAt,
        LocalDateTime lastSyncedAt) {
}
