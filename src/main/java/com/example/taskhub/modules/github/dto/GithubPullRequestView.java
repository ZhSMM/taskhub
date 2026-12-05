package com.example.taskhub.modules.github.dto;

import java.time.Instant;

/**
 * GitHub Pull Request 的只读视图（对应 {@code GET /repos/{owner}/{repo}/pulls}）。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * @param number         PR 编号
 * @param title          标题
 * @param state          状态：open / closed（merged 单独看 mergedAt）
 * @param htmlUrl        网页地址
 * @param user           发起人
 * @param body           正文
 * @param createdAt      创建时间
 * @param updatedAt      最后更新时间
 * @param closedAt       关闭时间
 * @param mergedAt       合并时间（非 null 说明已合并）
 * @param draft          是否是草稿 PR
 * @param additions      新增行数
 * @param deletions      删除行数
 * @param changedFiles   改动文件数
 * @param comments       评论数
 * @param reviewDecision 评审结论：APPROVED / CHANGES_REQUESTED / REVIEW_REQUIRED
 * @param head           源分支
 * @param base           目标分支
 */
public record GithubPullRequestView(
        Integer number,
        String title,
        String state,
        String htmlUrl,
        GithubUserView user,
        String body,
        Instant createdAt,
        Instant updatedAt,
        Instant closedAt,
        Instant mergedAt,
        Boolean draft,
        Integer additions,
        Integer deletions,
        Integer changedFiles,
        Integer comments,
        String reviewDecision,
        BranchRef head,
        BranchRef base) {

    /**
     * 分支引用。
     *
     * @param ref 分支名
     * @param sha 提交 SHA
     */
    public record BranchRef(String ref, String sha) {
    }
}
