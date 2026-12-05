package com.example.taskhub.modules.github.dto;

import java.time.Instant;
import java.util.List;

/**
 * GitHub Issue 的只读视图（对应 {@code GET /repos/{owner}/{repo}/issues} 的响应）。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * <p><b>一个容易踩的坑：</b>GitHub 的 issues 接口<strong>会把 Pull Request 也一起返回</strong>，
 * 因为 PR 在 GitHub 内部也是一种特殊的 Issue。所以判断「这是不是 PR」要看
 * {@code pullRequest} 字段有没有值，不能只看接口路径。
 *
 * @param number      Issue 编号（仓库内递增，从 1 开始）
 * @param title       标题
 * @param state       状态：open / closed
 * @param body        正文
 * @param htmlUrl     网页地址
 * @param user        提交人
 * @param labels      标签
 * @param assignees   被指派人
 * @param comments    评论数
 * @param createdAt   创建时间
 * @param updatedAt   最后更新时间
 * @param closedAt    关闭时间
 * @param pullRequest 非 null 说明它其实是一个 Pull Request
 */
public record GithubIssueView(
        Integer number,
        String title,
        String state,
        String body,
        String htmlUrl,
        GithubUserView user,
        List<GithubLabelView> labels,
        List<GithubUserView> assignees,
        Integer comments,
        Instant createdAt,
        Instant updatedAt,
        Instant closedAt,
        PullRequestMarker pullRequest) {

    /**
     * PR 标记：只有 PR 才有这个字段。
     *
     * <p>用嵌套 record 而不是 {@code Map}，是为了在代码里明确知道「有这个字段就说明是 PR」。
     */
    public record PullRequestMarker(String url, String htmlUrl) {
    }
}
