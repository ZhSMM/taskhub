package com.example.taskhub.modules.github.dto;

import java.time.Instant;

/**
 * GraphQL 版仓库概览。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * <p><b>它和 REST 版看板有什么区别：</b>
 * REST 是「一个接口返回一种资源」，想看仓库 + Issue 数 + PR 数就得发 3 个请求；
 * GraphQL 是「一次请求里写清楚要哪些字段」，GitHub 只返回你点名的字段。
 * 字段少时 GraphQL 省流量，字段多时 REST 反而更简单。
 *
 * @param repository    仓库信息
 * @param viewer        当前 token 对应的账号
 */
public record GraphqlOverview(GraphqlRepository repository, GraphqlViewer viewer) {

    /**
     * GraphQL 仓库节点。
     *
     * @param nameWithOwner 仓库全名
     * @param description   简介
     * @param stargazerCount Star 数
     * @param forkCount      Fork 数
     * @param issues         Issue 统计
     * @param pullRequests   PR 统计
     * @param defaultBranchRef 默认分支
     * @param latestRelease  最新发布
     */
    public record GraphqlRepository(
            String nameWithOwner,
            String description,
            Integer stargazerCount,
            Integer forkCount,
            GraphqlCounts issues,
            GraphqlCounts pullRequests,
            GraphqlBranch defaultBranchRef,
            GraphqlRelease latestRelease) {
    }

    /**
     * 计数节点：GraphQL 里常见 {@code { totalCount } } 这种结构。
     */
    public record GraphqlCounts(Integer totalCount) {
    }

    /**
     * 分支节点。
     */
    public record GraphqlBranch(GraphqlTarget target) {
    }

    /**
     * 分支指向的目标（这里只取到 commit）。
     */
    public record GraphqlTarget(GraphqlHistory history) {
    }

    /**
     * 提交历史统计。
     */
    public record GraphqlHistory(Integer totalCount) {
    }

    /**
     * 发布节点。
     */
    public record GraphqlRelease(String tagName, Instant publishedAt) {
    }

    /**
     * 当前登录账号。
     */
    public record GraphqlViewer(String login) {
    }
}
