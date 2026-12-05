package com.example.taskhub.modules.github.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.github.config.GithubProperties;
import com.example.taskhub.modules.github.dto.GraphqlEnvelope;
import com.example.taskhub.modules.github.dto.GraphqlOverview;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * GitHub GraphQL API 调用。
 *
 * <p>在架构中的位置：modules/github 模块的业务层。
 *
 * <p><b>GraphQL 是什么：</b>
 * REST 的思路是「一个 URL 对应一种资源」，想组合多个资源就得发多个请求；
 * GraphQL 的思路是「一次请求里写清楚要哪些字段」，服务端按需返回。
 * 两者不是替代关系，而是「简单查询用 REST，复杂聚合用 GraphQL」。
 *
 * <p><b>三个必须记住的规则：</b>
 * <ol>
 *   <li>所有查询都发往同一个地址 {@code POST /graphql}，查询内容放在请求体的 {@code query} 字段里；</li>
 *   <li><b>出错时 HTTP 状态码仍然是 200</b>，真正的错误在响应体的 {@code errors} 数组里。
 *       所以必须同时检查 {@code errors}，只看 HTTP 状态码会把失败当成功；</li>
 *   <li>变量要用 {@code $变量名} 占位，并通过 {@code variables} 传值，
 *       不要把用户输入直接拼进查询字符串（那是 SQL 注入的同款问题）。</li>
 * </ol>
 */
@Service
public class GithubGraphqlService {

    private static final Logger log = LoggerFactory.getLogger(GithubGraphqlService.class);

    /**
     * 仓库概览查询。
     *
     * <p>{@code text block}（Java 15+ 的 """...""" 语法）写多行字符串，
     * 比一长串字符串拼接好读得多。
     */
    private static final String OVERVIEW_QUERY = """
            query RepoOverview($owner: String!, $name: String!) {
              viewer {
                login
              }
              repository(owner: $owner, name: $name) {
                nameWithOwner
                description
                stargazerCount
                forkCount
                issues(states: OPEN) { totalCount }
                pullRequests(states: OPEN) { totalCount }
                defaultBranchRef {
                  target {
                    ... on Commit {
                      history { totalCount }
                    }
                  }
                }
                latestRelease {
                  tagName
                  publishedAt
                }
              }
            }
            """;

    private final RestClient githubGraphqlClient;
    private final GithubProperties properties;

    public GithubGraphqlService(RestClient githubGraphqlClient, GithubProperties properties) {
        this.githubGraphqlClient = githubGraphqlClient;
        this.properties = properties;
    }

    /**
     * 查仓库概览（GraphQL 版）。
     *
     * @param owner 仓库所有者
     * @param repo  仓库名
     */
    public GraphqlOverview fetchOverview(String owner, String repo) {
        if (!properties.hasToken()) {
            throw new BizException(ErrorCode.GITHUB_NOT_CONFIGURED);
        }

        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("owner", owner);
        variables.put("name", repo);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("query", OVERVIEW_QUERY);
        payload.put("variables", variables);

        GraphqlEnvelope<GraphqlOverview> envelope;
        try {
            // 必须用 ParameterizedTypeReference 把泛型信息带上去。
            // 只写 body(GraphqlEnvelope.class) 的话，Jackson 不知道 data 字段该解析成什么类型，
            // 会塞一个 LinkedHashMap 进来，运行期再强转就抛 ClassCastException。
            envelope = githubGraphqlClient.post()
                    // 用配置里的完整地址（https://api.github.com/graphql）
                    .uri(properties.getGraphqlUrl())
                    .body(payload)
                    .retrieve()
                    .body(new ParameterizedTypeReference<GraphqlEnvelope<GraphqlOverview>>() {
                    });
        } catch (RestClientResponseException e) {
            log.warn("GraphQL 调用失败: HTTP {}", e.getStatusCode().value());
            throw new BizException(ErrorCode.GITHUB_REQUEST_FAILED,
                    "GraphQL 调用失败：HTTP " + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            log.warn("GraphQL 连接失败: {}", e.getMessage());
            throw new BizException(ErrorCode.GITHUB_REQUEST_FAILED,
                    "无法连接 GitHub：" + e.getMessage());
        }

        // GraphQL 的错误不走 HTTP 状态码，必须单独检查
        if (envelope == null) {
            throw new BizException(ErrorCode.GITHUB_REQUEST_FAILED, "GraphQL 返回了空响应");
        }
        if (envelope.errors() != null && !envelope.errors().isEmpty()) {
            String message = envelope.errors().stream()
                    .map(GraphqlEnvelope.GraphqlError::message)
                    .reduce((a, b) -> a + "；" + b)
                    .orElse("未知错误");
            log.warn("GraphQL 返回错误: {}", message);
            throw new BizException(ErrorCode.GITHUB_REQUEST_FAILED, "GraphQL 查询失败：" + message);
        }
        if (envelope.data() == null) {
            throw new BizException(ErrorCode.GITHUB_REQUEST_FAILED, "GraphQL 返回中没有 data 字段");
        }
        return envelope.data();
    }
}
