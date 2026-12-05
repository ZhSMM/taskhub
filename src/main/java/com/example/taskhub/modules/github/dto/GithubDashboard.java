package com.example.taskhub.modules.github.dto;

import java.time.Instant;
import java.util.List;

/**
 * GitHub 仓库看板：把「仓库信息 + 开放 Issue + 开放 PR + 最新提交 + 额度」汇总成一屏。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层，是本模块最核心的输出对象。
 *
 * <p><b>设计要点：一个接口返回一屏数据，而不是前端发 5 个请求。</b>
 * 这在真实项目里叫「聚合接口（BFF）」——减少往返次数，前端渲染更快。
 * 代价是这个接口会更慢，所以里面的数据量要控制住（比如提交只取最近 5 条）。
 *
 * @param repo          仓库信息
 * @param openIssues    当前开放的 Issue（最近若干条）
 * @param openPulls     当前开放的 PR
 * @param latestCommits 最近提交
 * @param rateLimit     API 额度
 * @param generatedAt   生成时间
 */
public record GithubDashboard(
        GithubRepoView repo,
        List<GithubIssueView> openIssues,
        List<GithubPullRequestView> openPulls,
        List<GithubCommitView> latestCommits,
        GithubRateLimitView rateLimit,
        Instant generatedAt) {
}
