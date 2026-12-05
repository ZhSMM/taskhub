package com.example.taskhub.modules.github.dto;

/**
 * GitHub API 调用额度（对应 {@code GET /rate_limit}）。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * <p><b>为什么要在意它：</b>GitHub 对 API 调用有频率限制。
 * 未登录（不带 Token）是 60 次/小时，带 Token 是 5000 次/小时。
 * 超了会返回 403 并带 {@code Retry-After} 头。做个看板把剩余额度显示出来，
 * 就能在写代码阶段就发现「快用完了」，而不是等线上报错。
 *
 * @param resources 各类资源的额度明细
 * @param rate      当前生效的额度（core）
 */
public record GithubRateLimitView(GithubRateResources resources, RateBucket rate) {

    /**
     * 各资源池的额度。
     *
     * @param core               REST API 核心额度
     * @param search             搜索接口额度
     * @param graphql            GraphQL 接口额度
     * @param integrationManifest 集成清单额度
     */
    public record GithubRateResources(
            RateBucket core,
            RateBucket search,
            RateBucket graphql,
            RateBucket integrationManifest) {
    }

    /**
     * 额度桶。
     *
     * @param limit     总配额
     * @param remaining 剩余次数
     * @param reset     重置时间（Unix 秒）
     * @param used      已用次数
     */
    public record RateBucket(Integer limit, Integer remaining, Long reset, Integer used) {
    }
}
