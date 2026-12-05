package com.example.taskhub.modules.github.dto;

/**
 * GitHub 仓库贡献者（对应 {@code GET /repos/{owner}/{repo}/contributors}）。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * @param login        用户名
 * @param contributions 提交次数
 * @param avatarUrl    头像
 * @param htmlUrl      主页
 */
public record GithubContributorView(
        String login,
        Integer contributions,
        String avatarUrl,
        String htmlUrl) {
}
