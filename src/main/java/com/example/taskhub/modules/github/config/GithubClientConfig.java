package com.example.taskhub.modules.github.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * GitHub HTTP 客户端配置。
 *
 * <p>在架构中的位置：modules/github 模块的配置层。
 *
 * <p><b>用到的 Spring Boot API：</b>
 * <ul>
 *   <li>{@code @EnableConfigurationProperties} —— 把 {@code application.yml} 里的
 *       {@code github.*} 映射成 {@link GithubProperties} 对象。</li>
 *   <li>{@code RestClient.Builder} —— Spring Boot 4 通过
 *       {@code spring-boot-starter-restclient} 自动提供一个原型作用域的 Builder，
 *       我们注入它再定制即可，<b>不要自己 new RestClient()</b>。</li>
 * </ul>
 *
 * <p><b>三个必须记住的 GitHub 规则（少了任何一个都会 401/403）：</b>
 * <ol>
 *   <li><b>User-Agent 必填</b>：不带 UA 的请求会被 GitHub 直接拒绝。</li>
 *   <li><b>Authorization: Bearer &lt;token&gt;</b>：token 缺失时不要发这个头
 *       （发一个空的 Bearer 反而会让 GitHub 报 401，语义还不一样）。</li>
 *   <li><b>Accept: application/vnd.github+json</b> +
 *       {@code X-GitHub-Api-Version: 2022-11-28}：告诉 GitHub 用哪一版 API。</li>
 * </ol>
 *
 * <p><b>为什么要给这个客户端单独配一个 JSON 序列化器：</b>
 * GitHub 返回的字段是 snake_case（{@code stargazers_count}、{@code created_at}），
 * 而 Java 习惯 camelCase。我们在 <b>这个客户端专属</b> 的 JsonMapper 上开启
 * {@code SNAKE_CASE} 命名策略，这样 DTO 里就能写干净的 {@code stargazersCount}，
 * 而应用其它地方（对外返回给前端）仍然用默认的 camelCase，互不影响。
 */
@Configuration
@EnableConfigurationProperties(GithubProperties.class)
public class GithubClientConfig {

    /**
     * 调 GitHub REST API 的客户端。
     *
     * <p>{@code RestClient.Builder} 是原型作用域的，每次注入拿到的是新实例，
     * 所以这里加的默认头不会污染其它 RestClient。
     */
    @Bean
    public RestClient githubRestClient(RestClient.Builder builder, GithubProperties properties) {
        return builder
                .baseUrl(properties.getApiUrl())
                .defaultHeader(HttpHeaders.USER_AGENT, properties.getUserAgent())
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
                .requestFactory(requestFactory(properties))
                .configureMessageConverters(converters ->
                        converters.withJsonConverter(new JacksonJsonHttpMessageConverter(snakeCaseMapper())))
                .apply(b -> {
                    // Token 没配就不要发 Authorization 头
                    if (properties.hasToken()) {
                        b.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getToken());
                    }
                })
                .build();
    }

    /**
     * 调 GitHub GraphQL API 的客户端。
     *
     * <p>GraphQL 只有一个入口 {@code POST /graphql}，所有查询都走它，
     * 所以单独建一个客户端，避免和 REST 的 baseUrl 打架。
     *
     * <p><b>注意这里没有设 baseUrl：</b>GraphQL 的地址在配置里是完整的一整条
     * （{@code https://api.github.com/graphql}），请求时直接用绝对地址。
     * 如果设成 baseUrl 再用 {@code .uri("/")}，路径会被重置回站点根目录，
     * 结果就是 404 —— 这是个很容易踩的坑。
     *
     * <p><b>注意这里用的是默认命名策略（camelCase），和 REST 客户端不一样：</b>
     * GitHub 的 REST API 返回 snake_case（{@code stargazers_count}），
     * 而 GraphQL 返回的是 camelCase（{@code stargazerCount}）——
     * 因为 GraphQL 的字段名是 schema 里定义的驼峰名。
     * 所以两个客户端必须用不同的 JSON 命名策略。
     */
    @Bean
    public RestClient githubGraphqlClient(RestClient.Builder builder, GithubProperties properties) {
        return builder
                .defaultHeader(HttpHeaders.USER_AGENT, properties.getUserAgent())
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
                .requestFactory(requestFactory(properties))
                .configureMessageConverters(converters ->
                        converters.withJsonConverter(new JacksonJsonHttpMessageConverter(JsonMapper.builder().build())))
                .apply(b -> {
                    if (properties.hasToken()) {
                        b.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getToken());
                    }
                })
                .build();
    }

    /**
     * snake_case 命名的 JSON 序列化器。
     *
     * <p>注意包名：Spring Boot 4 用的是 <b>Jackson 3</b>，
     * 序列化类在 {@code tools.jackson.databind} 下（Jackson 2 是 {@code com.fasterxml.jackson.databind}）。
     */
    private JsonMapper snakeCaseMapper() {
        return JsonMapper.builder()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build();
    }

    /**
     * 用 JDK 自带的 HttpClient 作为底层实现。
     *
     * <p>Spring Boot 4 默认也是它。好处是<strong>不需要额外依赖</strong>
     * （不像 Apache HttpClient 要单独加 jar），并且原生支持 HTTP/2。
     */
    private JdkClientHttpRequestFactory requestFactory(GithubProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()));
        return factory;
    }
}
