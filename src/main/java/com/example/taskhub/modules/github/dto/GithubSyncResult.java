package com.example.taskhub.modules.github.dto;

/**
 * 一次同步操作的结果。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * <p><b>为什么要设计成「结果对象」而不是直接返回成功/失败：</b>
 * 同步是「部分成功」的高发场景——10 个任务里可能 8 个成功、2 个失败。
 * 如果只返回 true/false，调用方无法知道哪几条出了问题；
 * 返回这种带明细的对象，前端就能逐条提示。
 *
 * @param direction 同步方向：PUSH（本地→远端）/ PULL（远端→本地）
 * @param success    是否全部成功
 * @param message    整体说明
 * @param details    逐条明细
 */
public record GithubSyncResult(
        String direction,
        boolean success,
        String message,
        java.util.List<SyncDetail> details) {

    /**
     * 单条同步明细。
     *
     * @param taskId       关联的任务 ID
     * @param issueNumber  GitHub Issue 编号
     * @param issueUrl     Issue 网页地址
     * @param action       本次做了什么：CREATED / UPDATED / SKIPPED / FAILED
     * @param message      说明
     */
    public record SyncDetail(
            Long taskId,
            Integer issueNumber,
            String issueUrl,
            String action,
            String message) {
    }
}
