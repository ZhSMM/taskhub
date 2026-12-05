package com.example.taskhub.modules.github.dto;

/**
 * GitHub 仓库信息（对应 {@code GET /repos/{owner}/{repo}} 的响应）。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * @param fullName        仓库全名，形如 {@code ZhSMM/taskhub}
 * @param name            仓库名
 * @param description     仓库简介
 * @param htmlUrl         网页地址
 * @param homepage        主页地址（可能为 null）
 * @param language        主语言
 * @param stargazersCount Star 数
 * @param forksCount      Fork 数
 * @param watchersCount   关注数
 * @param openIssuesCount 未关闭 Issue 数
 * @param defaultBranch   默认分支
 * @param topics          仓库标签（需要 special media type 才稳定返回，这里做兜底）
 * @param owner           仓库所有者
 * @param license         开源许可证
 * @param createdAt       创建时间
 * @param updatedAt       最后更新时间
 * @param pushedAt        最后一次推送时间
 * @param fork            是否是别人的仓库 fork
 * @param archived        是否已归档
 */
public record GithubRepoView(
        String fullName,
        String name,
        String description,
        String htmlUrl,
        String homepage,
        String language,
        Integer stargazersCount,
        Integer forksCount,
        Integer watchersCount,
        Integer openIssuesCount,
        String defaultBranch,
        java.util.List<String> topics,
        GithubUserView owner,
        GithubLicenseView license,
        java.time.Instant createdAt,
        java.time.Instant updatedAt,
        java.time.Instant pushedAt,
        Boolean fork,
        Boolean archived) {

    /**
     * 许可证信息。
     *
     * <p>嵌套 record：它只在仓库信息里出现，单独开一个文件反而啰嗦。
     */
    public record GithubLicenseView(String key, String name, String spdxId) {
    }
}
