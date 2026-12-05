package com.example.taskhub.modules.github.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.github.config.GithubProperties;
import com.example.taskhub.modules.github.dto.GithubIssueView;
import com.example.taskhub.modules.github.dto.GithubRepoView;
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
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * GitHub REST 调用的单元测试。
 *
 * <p><b>测的是什么：</b>
 * <ul>
 *   <li>URL、查询参数、请求体对不对；</li>
 *   <li><b>snake_case → camelCase 的映射是否生效</b>（这是本模块最容易出错的地方）；</li>
 *   <li>GitHub 返回 4xx 时有没有被翻译成我们自己的业务异常。</li>
 * </ul>
 *
 * <p><b>用到的测试技术：</b>
 * {@link MockRestServiceServer} —— Spring 提供的「假 HTTP 服务器」。
 * 它把请求工厂换成 mock，于是 {@code RestClient} 发出的请求不会真的走网络，
 * 我们可以断言「发出去的请求长什么样」和「回来的 JSON 解析成什么」。
 */
class GithubApiServiceTest {

    private MockRestServiceServer server;
    private GithubApiService service;
    private GithubProperties properties;

    @BeforeEach
    void setUp() {
        properties = new GithubProperties();
        properties.setToken("test-token");
        properties.setOwner("ZhSMM");
        properties.setRepo("taskhub");

        RestClient.Builder builder = RestClient.builder();
        // createServer 会把 builder 的请求工厂换成 mock，之后 build() 出来的客户端不会走真实网络
        server = MockRestServiceServer.createServer(builder);

        RestClient client = builder
                .baseUrl(properties.getApiUrl())
                .defaultHeader(HttpHeaders.USER_AGENT, properties.getUserAgent())
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getToken())
                // 和生产配置保持一致：用 snake_case 命名的序列化器
                .configureMessageConverters(converters -> converters.withJsonConverter(
                        new JacksonJsonHttpMessageConverter(JsonMapper.builder()
                                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                                .build())))
                .build();

        service = new GithubApiService(client, properties);
    }

    @Test
    @DisplayName("查询仓库：GitHub 的 snake_case 字段被正确映射成 camelCase")
    void getRepositoryMapsSnakeCaseFields() {
        server.expect(requestTo("https://api.github.com/repos/ZhSMM/taskhub"))
                .andExpect(method(org.springframework.http.HttpMethod.GET))
                .andExpect(header(HttpHeaders.USER_AGENT, "TaskHub-SpringBoot4-Demo"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
                .andRespond(withSuccess("""
                        {
                          "full_name": "ZhSMM/taskhub",
                          "name": "taskhub",
                          "description": "示例工程",
                          "html_url": "https://github.com/ZhSMM/taskhub",
                          "stargazers_count": 42,
                          "forks_count": 7,
                          "open_issues_count": 3,
                          "default_branch": "main",
                          "topics": ["java", "spring-boot"],
                          "owner": {"login": "ZhSMM", "id": 100, "type": "User"},
                          "license": {"key": "mit", "name": "MIT License", "spdx_id": "MIT"},
                          "created_at": "2026-11-25T08:00:00Z",
                          "pushed_at": "2026-12-05T07:30:00Z",
                          "archived": false
                        }
                        """, MediaType.APPLICATION_JSON));

        GithubRepoView repo = service.getRepository("ZhSMM", "taskhub");

        assertThat(repo.fullName()).isEqualTo("ZhSMM/taskhub");
        // 关键断言：stargazers_count 映射成了 stargazersCount
        assertThat(repo.stargazersCount()).isEqualTo(42);
        assertThat(repo.forksCount()).isEqualTo(7);
        assertThat(repo.openIssuesCount()).isEqualTo(3);
        assertThat(repo.defaultBranch()).isEqualTo("main");
        assertThat(repo.topics()).containsExactly("java", "spring-boot");
        assertThat(repo.owner().login()).isEqualTo("ZhSMM");
        assertThat(repo.license().spdxId()).isEqualTo("MIT");
        assertThat(repo.pushedAt()).isNotNull();
        server.verify();
    }

    @Test
    @DisplayName("查询 Issue 列表：分页参数与 state 正确传给 GitHub")
    void listIssuesPassesQueryParams() {
        server.expect(requestTo("https://api.github.com/repos/ZhSMM/taskhub/issues?state=open&per_page=3&page=2"))
                .andExpect(method(org.springframework.http.HttpMethod.GET))
                .andRespond(withSuccess("""
                        [
                          {
                            "number": 7,
                            "title": "修复登录闪退",
                            "state": "open",
                            "body": "复现步骤…",
                            "html_url": "https://github.com/ZhSMM/taskhub/issues/7",
                            "comments": 2,
                            "user": {"login": "ZhSMM"},
                            "labels": [{"name": "bug", "color": "d73a4a"}],
                            "created_at": "2026-12-01T02:00:00Z",
                            "updated_at": "2026-12-02T03:00:00Z"
                          }
                        ]
                        """, MediaType.APPLICATION_JSON));

        var issues = service.listIssues("ZhSMM", "taskhub", "open", 2, 3);

        assertThat(issues).hasSize(1);
        GithubIssueView issue = issues.get(0);
        assertThat(issue.number()).isEqualTo(7);
        assertThat(issue.state()).isEqualTo("open");
        assertThat(issue.user().login()).isEqualTo("ZhSMM");
        assertThat(issue.labels()).hasSize(1);
        assertThat(issue.labels().get(0).name()).isEqualTo("bug");
        server.verify();
    }

    @Test
    @DisplayName("新建 Issue：请求体包含标题、正文和标签")
    void createIssueSendsExpectedBody() {
        server.expect(requestTo("https://api.github.com/repos/ZhSMM/taskhub/issues"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().json("""
                        {"title": "来自 TaskHub 的任务", "body": "正文内容", "labels": ["taskhub"]}
                        """, false))
                .andRespond(withSuccess("""
                        {"number": 12, "title": "来自 TaskHub 的任务", "state": "open",
                         "html_url": "https://github.com/ZhSMM/taskhub/issues/12"}
                        """, MediaType.APPLICATION_JSON));

        GithubIssueView created = service.createIssue("ZhSMM", "taskhub", "来自 TaskHub 的任务", "正文内容", java.util.List.of("taskhub"));

        assertThat(created.number()).isEqualTo(12);
        assertThat(created.htmlUrl()).contains("/issues/12");
        server.verify();
    }

    @Test
    @DisplayName("更新 Issue：只发送非 null 字段，避免把标题清空")
    void updateIssueOmitsNullFields() {
        server.expect(requestTo("https://api.github.com/repos/ZhSMM/taskhub/issues/12"))
                .andExpect(method(org.springframework.http.HttpMethod.PATCH))
                // 只传了 state，body 里不能出现 title / body
                .andExpect(content().json("{\"state\": \"closed\"}", false))
                .andRespond(withSuccess("""
                        {"number": 12, "title": "原标题", "state": "closed"}
                        """, MediaType.APPLICATION_JSON));

        service.updateIssue("ZhSMM", "taskhub", 12, null, null, "closed");

        server.verify();
    }

    @Test
    @DisplayName("没有配置 Token：直接抛业务异常，不会发出注定 401 的请求")
    void throwsWhenTokenMissing() {
        properties.setToken("");

        assertThatThrownBy(() -> service.getRepository("ZhSMM", "taskhub"))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.GITHUB_NOT_CONFIGURED);
    }

    @Test
    @DisplayName("GitHub 返回 404：被翻译成业务异常，且错误信息里带状态码")
    void translatesHttpErrorToBizException() {
        server.expect(requestTo("https://api.github.com/repos/ZhSMM/not-exist"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"message\": \"Not Found\"}"));

        assertThatThrownBy(() -> service.getRepository("ZhSMM", "not-exist"))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.GITHUB_REQUEST_FAILED)
                .hasMessageContaining("404");
    }
}
