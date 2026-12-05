package com.example.taskhub.modules.github.controller;

import com.example.taskhub.common.api.Result;
import com.example.taskhub.modules.github.config.GithubProperties;
import com.example.taskhub.modules.github.dto.GithubCommitView;
import com.example.taskhub.modules.github.dto.GithubContributorView;
import com.example.taskhub.modules.github.dto.GithubDashboard;
import com.example.taskhub.modules.github.dto.GithubIssueLinkView;
import com.example.taskhub.modules.github.dto.GithubIssueView;
import com.example.taskhub.modules.github.dto.GithubLabelView;
import com.example.taskhub.modules.github.dto.GithubPullRequestView;
import com.example.taskhub.modules.github.dto.GithubRateLimitView;
import com.example.taskhub.modules.github.dto.GithubRepoView;
import com.example.taskhub.modules.github.dto.GithubSyncDiffItem;
import com.example.taskhub.modules.github.dto.GithubSyncResult;
import com.example.taskhub.modules.github.dto.GraphqlOverview;
import com.example.taskhub.modules.github.service.GithubApiService;
import com.example.taskhub.modules.github.service.GithubDashboardService;
import com.example.taskhub.modules.github.service.GithubGraphqlService;
import com.example.taskhub.modules.github.service.GithubIssueSyncService;
import com.example.taskhub.modules.github.service.GithubWebhookService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * GitHub 集成模块的接口层。
 *
 * <p>在架构中的位置：modules/github 模块的接口层。
 *
 * <p><b>本模块演示三件事：</b>
 * <table border="1">
 *   <tr><th>能力</th><th>接口</th><th>看点</th></tr>
 *   <tr><td>只读看板</td><td>{@code /api/github/dashboard}</td><td>RestClient 调 REST API、snake_case 映射、聚合接口</td></tr>
 *   <tr><td>GraphQL</td><td>{@code /api/github/graphql/overview}</td><td>一次请求取多个维度的数据、errors 数组里的真错误</td></tr>
 *   <tr><td>Issue↔任务同步</td><td>{@code /api/github/sync/*}</td><td>双向同步、状态映射、差异比对</td></tr>
 *   <tr><td>Webhook</td><td>{@code /api/github/webhook}</td><td>HMAC-SHA256 签名校验、原始字节</td></tr>
 * </table>
 *
 * <p><b>安全说明：</b>
 * <ul>
 *   <li>GitHub 的 Token 只在服务端使用，任何接口都不会把它返回给前端；</li>
 *   <li>写操作（push / pull）限管理员；</li>
 *   <li>Webhook 入口在 SecurityConfig 里单独放行（GitHub 不会带我们的 JWT），
 *       它的身份验证靠 HMAC 签名。</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/github")
public class GithubController {

    private final GithubApiService apiService;
    private final GithubDashboardService dashboardService;
    private final GithubGraphqlService graphqlService;
    private final GithubIssueSyncService syncService;
    private final GithubWebhookService webhookService;
    private final GithubProperties properties;

    public GithubController(GithubApiService apiService,
                            GithubDashboardService dashboardService,
                            GithubGraphqlService graphqlService,
                            GithubIssueSyncService syncService,
                            GithubWebhookService webhookService,
                            GithubProperties properties) {
        this.apiService = apiService;
        this.dashboardService = dashboardService;
        this.graphqlService = graphqlService;
        this.syncService = syncService;
        this.webhookService = webhookService;
        this.properties = properties;
    }

    // ------------------------------------------------------------------
    // 只读看板
    // ------------------------------------------------------------------

    /** 一屏看完仓库：信息 + 开放 Issue + 开放 PR + 最近提交 + API 额度。 */
    @GetMapping("/dashboard")
    public Result<GithubDashboard> dashboard(@RequestParam(required = false) String owner,
                                             @RequestParam(required = false) String repo) {
        return Result.ok(dashboardService.build(owner, repo));
    }

    /** 仓库详情。 */
    @GetMapping("/repo")
    public Result<GithubRepoView> repo(@RequestParam(required = false) String owner,
                                       @RequestParam(required = false) String repo) {
        return Result.ok(apiService.getRepository(ownerOrDefault(owner), repoOrDefault(repo)));
    }

    /** Issue 列表（注意：GitHub 的这个接口会连 PR 一起返回）。 */
    @GetMapping("/issues")
    public Result<List<GithubIssueView>> issues(@RequestParam(required = false) String owner,
                                                @RequestParam(required = false) String repo,
                                                @RequestParam(defaultValue = "open") String state,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return Result.ok(apiService.listIssues(ownerOrDefault(owner), repoOrDefault(repo), state, page, size));
    }

    /** Pull Request 列表。 */
    @GetMapping("/pulls")
    public Result<List<GithubPullRequestView>> pulls(@RequestParam(required = false) String owner,
                                                     @RequestParam(required = false) String repo,
                                                     @RequestParam(defaultValue = "open") String state,
                                                     @RequestParam(defaultValue = "20") int size) {
        return Result.ok(apiService.listPullRequests(ownerOrDefault(owner), repoOrDefault(repo), state, size));
    }

    /** 最近提交。 */
    @GetMapping("/commits")
    public Result<List<GithubCommitView>> commits(@RequestParam(required = false) String owner,
                                                   @RequestParam(required = false) String repo,
                                                   @RequestParam(defaultValue = "10") int size) {
        return Result.ok(apiService.listCommits(ownerOrDefault(owner), repoOrDefault(repo), size));
    }

    /** 贡献者。 */
    @GetMapping("/contributors")
    public Result<List<GithubContributorView>> contributors(@RequestParam(required = false) String owner,
                                                             @RequestParam(required = false) String repo,
                                                             @RequestParam(defaultValue = "20") int size) {
        return Result.ok(dashboardService.contributors(owner, repo, size));
    }

    /** 仓库标签。 */
    @GetMapping("/labels")
    public Result<List<GithubLabelView>> labels(@RequestParam(required = false) String owner,
                                                 @RequestParam(required = false) String repo,
                                                 @RequestParam(defaultValue = "30") int size) {
        return Result.ok(apiService.listLabels(ownerOrDefault(owner), repoOrDefault(repo), size));
    }

    /** API 调用额度。 */
    @GetMapping("/rate-limit")
    public Result<GithubRateLimitView> rateLimit() {
        return Result.ok(apiService.getRateLimit());
    }

    // ------------------------------------------------------------------
    // GraphQL
    // ------------------------------------------------------------------

    /** GraphQL 版仓库概览：一次请求拿到多维数据。 */
    @GetMapping("/graphql/overview")
    public Result<GraphqlOverview> graphqlOverview(@RequestParam(required = false) String owner,
                                                   @RequestParam(required = false) String repo) {
        return Result.ok(graphqlService.fetchOverview(ownerOrDefault(owner), repoOrDefault(repo)));
    }

    // ------------------------------------------------------------------
    // Issue ↔ 任务同步
    // ------------------------------------------------------------------

    /** 已建立的关联关系列表。 */
    @GetMapping("/sync/links")
    public Result<List<GithubIssueLinkView>> links() {
        return Result.ok(syncService.listLinks());
    }

    /** 比对本地与远端，找出谁比谁新。 */
    @GetMapping("/sync/diff")
    public Result<List<GithubSyncDiffItem>> diff() {
        return Result.ok(syncService.diff());
    }

    /** 把一个本地任务推成 GitHub Issue（已关联则更新）。 */
    @PostMapping("/sync/push/{taskId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<GithubSyncResult> pushTask(@PathVariable Long taskId,
                                             @RequestParam(required = false) String operator) {
        return Result.ok(syncService.pushTask(taskId, operatorOrDefault(operator)));
    }

    /** 批量推送所有已关联的任务。 */
    @PostMapping("/sync/push-all")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<GithubSyncResult> pushAll(@RequestParam(required = false) String operator) {
        return Result.ok(syncService.pushAll(operatorOrDefault(operator)));
    }

    /** 把一个 GitHub Issue 拉成本地任务（已关联则更新）。 */
    @PostMapping("/sync/pull/{issueNumber}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<GithubSyncResult> pullIssue(@PathVariable Integer issueNumber,
                                              @RequestParam(required = false) String operator) {
        return Result.ok(syncService.pullIssue(issueNumber, operatorOrDefault(operator)));
    }

    // ------------------------------------------------------------------
    // Webhook
    // ------------------------------------------------------------------

    /**
     * GitHub Webhook 接收端。
     *
     * <p><b>为什么请求体是 {@code byte[]} 而不是对象：</b>
     * 签名是对原始字节算的。如果让 Spring 先把 JSON 解析成对象再重新序列化，
     * 字节顺序/空格可能变化，算出来的签名就对不上了。
     *
     * <p><b>这个接口在 SecurityConfig 里是 permitAll：</b>
     * GitHub 不会带我们的 JWT。但它靠 HMAC 签名来证明「我确实是 GitHub」。
     *
     * <p><b>签名不对时必须返回 4xx（而不是 200 + 业务错误码）：</b>
     * GitHub 是靠 HTTP 状态码判断「这次投递成功没有」的，
     * 返回 200 会被它当成成功，下次就不再重试了。
     */
    @PostMapping("/webhook")
    public ResponseEntity<Result<Map<String, String>>> webhook(
            @RequestHeader(value = "X-GitHub-Event", required = false) String event,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
            @RequestBody byte[] payload) {

        if (!webhookService.verifySignature(payload, signature)) {
            // 签名不对 = 不是 GitHub 发的，直接拒掉（并返回 403 让 GitHub 知道投递失败）
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Result.fail(40301, "Webhook 签名校验失败，已拒绝该请求"));
        }
        String message = webhookService.handleEvent(event, payload);
        return ResponseEntity.ok(Result.ok(Map.of("处理结果", message)));
    }

    // ------------------------------------------------------------------
    // 其它
    // ------------------------------------------------------------------

    /** 模块索引：一次性列出本模块提供的能力。 */
    @GetMapping("/index")
    public Result<List<Map<String, String>>> index() {
        return Result.ok(List.of(
                Map.of("能力", "只读看板", "接口", "GET /api/github/dashboard"),
                Map.of("能力", "仓库详情", "接口", "GET /api/github/repo"),
                Map.of("能力", "Issue 列表", "接口", "GET /api/github/issues"),
                Map.of("能力", "PR 列表", "接口", "GET /api/github/pulls"),
                Map.of("能力", "提交记录", "接口", "GET /api/github/commits"),
                Map.of("能力", "贡献者", "接口", "GET /api/github/contributors"),
                Map.of("能力", "API 额度", "接口", "GET /api/github/rate-limit"),
                Map.of("能力", "GraphQL 概览", "接口", "GET /api/github/graphql/overview"),
                Map.of("能力", "同步关系", "接口", "GET /api/github/sync/links"),
                Map.of("能力", "差异比对", "接口", "GET /api/github/sync/diff"),
                Map.of("能力", "推送到 GitHub", "接口", "POST /api/github/sync/push/{taskId}"),
                Map.of("能力", "从 GitHub 拉取", "接口", "POST /api/github/sync/pull/{issueNumber}"),
                Map.of("能力", "Webhook 接收", "接口", "POST /api/github/webhook"),
                Map.of("说明", "已配置 GitHub 凭证", "值", properties.hasToken() ? "是" : "否（请设置 GITHUB_TOKEN）"),
                Map.of("说明", "当前仓库", "值", properties.repoFullName())));
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private String ownerOrDefault(String owner) {
        return (owner == null || owner.isBlank()) ? properties.getOwner() : owner;
    }

    private String repoOrDefault(String repo) {
        return (repo == null || repo.isBlank()) ? properties.getRepo() : repo;
    }

    /**
     * 同步操作人：优先用请求参数，其次用固定的管理员账号。
     *
     * <p>生产环境应该从 SecurityContext 里取当前登录用户，
     * 这里为了让示例简单，直接允许用参数指定。
     */
    private String operatorOrDefault(String operator) {
        return (operator == null || operator.isBlank()) ? "admin" : operator;
    }
}
