package com.example.taskhub.modules.github.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.github.config.GithubProperties;
import com.example.taskhub.modules.github.dto.GithubCommitView;
import com.example.taskhub.modules.github.dto.GithubContributorView;
import com.example.taskhub.modules.github.dto.GithubIssueView;
import com.example.taskhub.modules.github.dto.GithubLabelView;
import com.example.taskhub.modules.github.dto.GithubPullRequestView;
import com.example.taskhub.modules.github.dto.GithubRateLimitView;
import com.example.taskhub.modules.github.dto.GithubRepoView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * GitHub REST API 的调用封装。
 *
 * <p>在架构中的位置：modules/github 模块的业务层。
 *
 * <p><b>这一层负责三件事：</b>
 * <ol>
 *   <li>把「URL + 参数 + 响应类型」翻译成一次 HTTP 调用；</li>
 *   <li>把 GitHub 的错误（404 仓库不存在、401 Token 无效、403 被限流）翻译成
 *       我们自己的 {@link BizException}，让前端拿到统一格式；</li>
 *   <li>不让 Token 出现在任何日志或响应里。</li>
 * </ol>
 *
 * <p><b>用到的 Spring Boot / Spring Framework API：</b>
 * {@code RestClient}（同步 HTTP 客户端，Spring Framework 6.1+ 提供）。
 * 它比老的 {@code RestTemplate} 简洁：链式调用、默认 4xx/5xx 抛异常。
 */
@Service
public class GithubApiService {

    private static final Logger log = LoggerFactory.getLogger(GithubApiService.class);

    private final RestClient githubRestClient;
    private final GithubProperties properties;

    public GithubApiService(RestClient githubRestClient, GithubProperties properties) {
        this.githubRestClient = githubRestClient;
        this.properties = properties;
    }

    // ------------------------------------------------------------------
    // 只读接口
    // ------------------------------------------------------------------

    /** 仓库详情。 */
    public GithubRepoView getRepository(String owner, String repo) {
        requireToken();
        return call("查询仓库 " + owner + "/" + repo, () -> githubRestClient.get()
                .uri("/repos/{owner}/{repo}", owner, repo)
                .retrieve()
                .body(GithubRepoView.class));
    }

    /**
     * Issue 列表。
     *
     * <p><b>注意：</b>GitHub 的这个接口会连 Pull Request 一起返回，
     * 因为 PR 内部也是一种 Issue。
     */
    public List<GithubIssueView> listIssues(String owner, String repo, String state, int page, int size) {
        requireToken();
        List<GithubIssueView> issues = call("查询 Issue 列表", () -> githubRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/repos/{owner}/{repo}/issues")
                        .queryParam("state", state)
                        .queryParam("per_page", size)
                        .queryParam("page", page)
                        .build(owner, repo))
                .retrieve()
                .body(new ParameterizedTypeReference<List<GithubIssueView>>() {}));
        return issues == null ? List.of() : issues;
    }

    /** 单个 Issue 详情。 */
    public GithubIssueView getIssue(String owner, String repo, int number) {
        requireToken();
        return call("查询 Issue #" + number, () -> githubRestClient.get()
                .uri("/repos/{owner}/{repo}/issues/{number}", owner, repo, number)
                .retrieve()
                .body(GithubIssueView.class));
    }

    /** Pull Request 列表。 */
    public List<GithubPullRequestView> listPullRequests(String owner, String repo, String state, int size) {
        requireToken();
        List<GithubPullRequestView> pulls = call("查询 PR 列表", () -> githubRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/repos/{owner}/{repo}/pulls")
                        .queryParam("state", state)
                        .queryParam("per_page", size)
                        .build(owner, repo))
                .retrieve()
                .body(new ParameterizedTypeReference<List<GithubPullRequestView>>() {}));
        return pulls == null ? List.of() : pulls;
    }

    /** 最近的提交。 */
    public List<GithubCommitView> listCommits(String owner, String repo, int size) {
        requireToken();
        List<GithubCommitView> commits = call("查询提交列表", () -> githubRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/repos/{owner}/{repo}/commits")
                        .queryParam("per_page", size)
                        .build(owner, repo))
                .retrieve()
                .body(new ParameterizedTypeReference<List<GithubCommitView>>() {}));
        return commits == null ? List.of() : commits;
    }

    /** 贡献者列表。 */
    public List<GithubContributorView> listContributors(String owner, String repo, int size) {
        requireToken();
        List<GithubContributorView> contributors = call("查询贡献者", () -> githubRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/repos/{owner}/{repo}/contributors")
                        .queryParam("per_page", size)
                        .build(owner, repo))
                .retrieve()
                .body(new ParameterizedTypeReference<List<GithubContributorView>>() {}));
        return contributors == null ? List.of() : contributors;
    }

    /** 仓库标签列表。 */
    public List<GithubLabelView> listLabels(String owner, String repo, int size) {
        requireToken();
        List<GithubLabelView> labels = call("查询标签列表", () -> githubRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/repos/{owner}/{repo}/labels")
                        .queryParam("per_page", size)
                        .build(owner, repo))
                .retrieve()
                .body(new ParameterizedTypeReference<List<GithubLabelView>>() {}));
        return labels == null ? List.of() : labels;
    }

    /** API 调用额度。 */
    public GithubRateLimitView getRateLimit() {
        requireToken();
        return call("查询调用额度", () -> githubRestClient.get()
                .uri("/rate_limit")
                .retrieve()
                .body(GithubRateLimitView.class));
    }

    // ------------------------------------------------------------------
    // 写接口
    // ------------------------------------------------------------------

    /**
     * 新建一个 Issue。
     *
     * @param title  标题
     * @param body   正文
     * @param labels 标签名列表
     */
    public GithubIssueView createIssue(String owner, String repo, String title, String body, List<String> labels) {
        requireToken();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("title", title);
        payload.put("body", body == null ? "" : body);
        if (labels != null && !labels.isEmpty()) {
            payload.put("labels", labels);
        }
        return call("创建 Issue", () -> githubRestClient.post()
                .uri("/repos/{owner}/{repo}/issues", owner, repo)
                .body(payload)
                .retrieve()
                .body(GithubIssueView.class));
    }

    /**
     * 更新一个 Issue（只传要改的字段）。
     *
     * <p><b>关键点：</b>GitHub 的 PATCH 是「部分更新」语义，
     * 但如果请求体里出现了 {@code "title": null}，GitHub 会真的把标题清空！
     * 所以这里用 Map，只 put 非 null 的值。
     */
    public GithubIssueView updateIssue(String owner, String repo, int number,
                                       String title, String body, String state) {
        requireToken();
        Map<String, Object> payload = new LinkedHashMap<>();
        if (title != null) {
            payload.put("title", title);
        }
        if (body != null) {
            payload.put("body", body);
        }
        if (state != null) {
            payload.put("state", state);
        }
        return call("更新 Issue #" + number, () -> githubRestClient.patch()
                .uri("/repos/{owner}/{repo}/issues/{number}", owner, repo, number)
                .body(payload)
                .retrieve()
                .body(GithubIssueView.class));
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    /**
     * 没配置 Token 就直接抛业务异常，而不是发一个注定 401 的请求。
     *
     * <p>错误文案里<strong>绝不包含 Token 内容</strong>。
     */
    private void requireToken() {
        if (!properties.hasToken()) {
            throw new BizException(ErrorCode.GITHUB_NOT_CONFIGURED);
        }
    }

    /**
     * 统一包一层异常处理：把 HTTP 错误翻译成业务异常。
     *
     * <p>{@code RestClient} 在收到 4xx/5xx 时会抛 {@link RestClientResponseException}，
     * 不处理的话会一路冒到全局兜底分支，前端只能看到笼统的「系统内部错误」，
     * 排查起来非常难受。这里把 GitHub 返回的错误体截断后带上，既好排查又不泄露敏感信息。
     */
    private <T> T call(String description, Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (RestClientResponseException e) {
            String detail = e.getResponseBodyAsString();
            if (detail != null && detail.length() > 300) {
                detail = detail.substring(0, 300) + "...";
            }
            log.warn("GitHub API 调用失败: {} -> HTTP {} {}", description, e.getStatusCode().value(), detail);
            throw new BizException(ErrorCode.GITHUB_REQUEST_FAILED,
                    "GitHub API 调用失败（" + description + "）：HTTP " + e.getStatusCode().value()
                            + (detail == null || detail.isBlank() ? "" : "，返回：" + detail));
        } catch (ResourceAccessException e) {
            log.warn("GitHub API 连接失败: {} -> {}", description, e.getMessage());
            throw new BizException(ErrorCode.GITHUB_REQUEST_FAILED,
                    "无法连接 GitHub（" + description + "）：" + e.getMessage());
        }
    }
}
