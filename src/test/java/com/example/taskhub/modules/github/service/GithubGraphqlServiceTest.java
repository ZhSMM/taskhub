package com.example.taskhub.modules.github.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.github.config.GithubProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * GitHub GraphQL 调用的单元测试。
 *
 * <p><b>重点测三件容易写错的事：</b>
 * <ol>
 *   <li>请求地址必须是 {@code https://api.github.com/graphql}（曾经因为 baseUrl + {@code .uri("/")} 拼成根路径而 404）；</li>
 *   <li>请求体里要有 {@code query} 和 {@code variables}；</li>
 *   <li><b>GraphQL 出错时 HTTP 仍然是 200</b>，错误在 {@code errors} 数组里，
 *       客户端必须自己检查，否则会把失败当成功。</li>
 * </ol>
 */
class GithubGraphqlServiceTest {

    private MockRestServiceServer server;
    private GithubGraphqlService service;
    private GithubProperties properties;

    @BeforeEach
    void setUp() {
        properties = new GithubProperties();
        properties.setToken("test-token");
        properties.setOwner("ZhSMM");
        properties.setRepo("taskhub");

        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.createServer(builder);

        RestClient client = builder
                .defaultHeader(HttpHeaders.USER_AGENT, properties.getUserAgent())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getToken())
                // GraphQL 返回的是 camelCase，用默认命名策略即可（REST 那边才用 snake_case）
                .configureMessageConverters(converters -> converters.withJsonConverter(
                        new JacksonJsonHttpMessageConverter(JsonMapper.builder().build())))
                .build();

        service = new GithubGraphqlService(client, properties);
    }

    @Test
    @DisplayName("GraphQL：请求地址、请求体、响应解析都正确")
    void sendsQueryAndParsesData() {
        server.expect(requestTo("https://api.github.com/graphql"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("query RepoOverview")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"owner\":\"ZhSMM\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"name\":\"taskhub\"")))
                .andRespond(withSuccess("""
                        {
                          "data": {
                            "viewer": {"login": "ZhSMM"},
                            "repository": {
                              "nameWithOwner": "ZhSMM/taskhub",
                              "stargazerCount": 12,
                              "forkCount": 3,
                              "issues": {"totalCount": 2},
                              "pullRequests": {"totalCount": 1},
                              "defaultBranchRef": {"target": {"history": {"totalCount": 8}}},
                              "latestRelease": {"tagName": "v1.0.0", "publishedAt": "2026-12-01T02:00:00Z"}
                            }
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        var overview = service.fetchOverview("ZhSMM", "taskhub");

        assertThat(overview.viewer().login()).isEqualTo("ZhSMM");
        assertThat(overview.repository().nameWithOwner()).isEqualTo("ZhSMM/taskhub");
        assertThat(overview.repository().stargazerCount()).isEqualTo(12);
        assertThat(overview.repository().issues().totalCount()).isEqualTo(2);
        assertThat(overview.repository().defaultBranchRef().target().history().totalCount()).isEqualTo(8);
        assertThat(overview.repository().latestRelease().tagName()).isEqualTo("v1.0.0");
        server.verify();
    }

    @Test
    @DisplayName("GraphQL：HTTP 200 但 errors 数组有内容时，必须当失败处理")
    void throwsWhenErrorsArrayIsNotEmpty() {
        server.expect(requestTo("https://api.github.com/graphql"))
                .andRespond(withSuccess("""
                        {
                          "data": null,
                          "errors": [
                            {"message": "Could not resolve to a Repository with the name 'nope'.", "type": "NOT_FOUND"}
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> service.fetchOverview("ZhSMM", "nope"))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.GITHUB_REQUEST_FAILED)
                .hasMessageContaining("Could not resolve to a Repository");
    }

    @Test
    @DisplayName("GraphQL：真正的 HTTP 错误（401）也要翻译成业务异常")
    void throwsOnHttpError() {
        server.expect(requestTo("https://api.github.com/graphql"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> service.fetchOverview("ZhSMM", "taskhub"))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.GITHUB_REQUEST_FAILED);
    }

    @Test
    @DisplayName("GraphQL：没配置 Token 时不发起请求")
    void throwsWhenTokenMissing() {
        properties.setToken("");

        assertThatThrownBy(() -> service.fetchOverview("ZhSMM", "taskhub"))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.GITHUB_NOT_CONFIGURED);
    }
}
