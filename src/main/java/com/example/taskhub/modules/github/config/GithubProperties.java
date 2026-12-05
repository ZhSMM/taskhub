package com.example.taskhub.modules.github.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * GitHub 集成的配置项。
 *
 * <p>在架构中的位置：modules/github 模块的配置层。
 *
 * <p><b>为什么要单独一个配置类：</b>
 * GitHub 接入需要 8 个左右的配置项（API 地址、Token、仓库、限流参数……）。
 * 如果散落在各个 Service 里用 {@code @Value} 硬塞，代码会很难看，
 * 而且「改了配置项名字」就会全工程报错。{@code @ConfigurationProperties} 可以把它们
 * 一次性映射成一个 Java 对象，改名只需要改一处。
 *
 * <p><b>怎么让它生效：</b>
 * 在 {@code GithubClientConfig} 上加 {@code @EnableConfigurationProperties(GithubProperties.class)}，
 * Spring Boot 就会把配置文件里 {@code github.*} 的值逐个塞进这个对象。
 *
 * <p><b>关于 Token：</b>
 * Token 只能通过环境变量 {@code GITHUB_TOKEN} 注入，<b>绝对不能写进代码仓库</b>。
 * 没有 Token 时本模块不会报错退出，而是返回一句友好的提示
 * （和 toolkit 模块里「本地没装 Redis」的处理方式一致）。
 */
@ConfigurationProperties(prefix = "github")
public class GithubProperties {

    /** GitHub REST API 根地址。 */
    private String apiUrl = "https://api.github.com";

    /** GitHub GraphQL API 地址。 */
    private String graphqlUrl = "https://api.github.com/graphql";

    /**
     * 访问令牌（PAT / OAuth token）。留空表示「没配置 GitHub 凭证」。
     * 生产环境用环境变量 {@code GITHUB_TOKEN} 注入。
     */
    private String token = "";

    /** 默认操作的仓库 owner（用户名或组织名）。 */
    private String owner = "";

    /** 默认操作的仓库名。 */
    private String repo = "";

    /** Webhook 签名密钥，用于校验 GitHub 回调的来源。留空表示不校验。 */
    private String webhookSecret = "";

    /** 列表接口默认每页条数（GitHub 用 {@code per_page} 参数）。 */
    private int defaultPageSize = 20;

    /** 连接超时（秒）。 */
    private int connectTimeoutSeconds = 5;

    /** 读取超时（秒）。 */
    private int readTimeoutSeconds = 15;

    /**
     * User-Agent。
     *
     * <p><b>GitHub 的硬性要求：</b>不带 User-Agent 的请求会被直接拒绝（403）。
     * 很多「为什么 GitHub API 返回 403」的帖子，根因就是漏了这个头。
     */
    private String userAgent = "TaskHub-SpringBoot4-Demo";

    /** 当前是否配置了可用的 Token。 */
    public boolean hasToken() {
        return token != null && !token.isBlank();
    }

    /** {@code owner/repo} 形式的仓库全名。 */
    public String repoFullName() {
        return owner + "/" + repo;
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }

    public String getGraphqlUrl() {
        return graphqlUrl;
    }

    public void setGraphqlUrl(String graphqlUrl) {
        this.graphqlUrl = graphqlUrl;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public String getRepo() {
        return repo;
    }

    public void setRepo(String repo) {
        this.repo = repo;
    }

    public String getWebhookSecret() {
        return webhookSecret;
    }

    public void setWebhookSecret(String webhookSecret) {
        this.webhookSecret = webhookSecret;
    }

    public int getDefaultPageSize() {
        return defaultPageSize;
    }

    public void setDefaultPageSize(int defaultPageSize) {
        this.defaultPageSize = defaultPageSize;
    }

    public int getConnectTimeoutSeconds() {
        return connectTimeoutSeconds;
    }

    public void setConnectTimeoutSeconds(int connectTimeoutSeconds) {
        this.connectTimeoutSeconds = connectTimeoutSeconds;
    }

    public int getReadTimeoutSeconds() {
        return readTimeoutSeconds;
    }

    public void setReadTimeoutSeconds(int readTimeoutSeconds) {
        this.readTimeoutSeconds = readTimeoutSeconds;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }
}
