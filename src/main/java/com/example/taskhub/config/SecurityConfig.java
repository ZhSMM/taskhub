package com.example.taskhub.config;

import com.example.taskhub.security.JwtAuthenticationFilter;
import com.example.taskhub.security.RestAccessDeniedHandler;
import com.example.taskhub.security.RestAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 配置：谁可以访问什么。
 *
 * <p>在架构中的位置：config 层，是整个工程安全策略的「总开关」。
 *
 * <p><b>本工程的安全模型（够用且好懂）：</b>
 * <ul>
 *   <li>登录接口、注册接口、健康检查：公开（{@code permitAll}）</li>
 *   <li>其余所有接口：必须带合法 Token（{@code authenticated}）</li>
 *   <li>管理员专属操作：靠方法上的 {@code @PreAuthorize("hasRole('ADMIN')")} 控制</li>
 *   <li>无状态：不创建 Session，每个请求靠 Token 自证身份</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // 开启方法级权限控制（@PreAuthorize / @PostAuthorize）
public class SecurityConfig {

    /**
     * 密码编码器。
     *
     * <p>用 BCrypt 而不是 MD5/SHA1，原因：MD5/SHA1 是「快速哈希」，可以一秒几十亿次，
     * 撞库时彩虹表一查就出来了。BCrypt 自带随机盐、且故意设计得很慢，
     * 反而更安全。注意 {@code matches} 用法：比对的是「明文 + 哈希」是否匹配，不是哈希相等。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 认证管理器：Security 内部用它执行「校验用户名密码」这一步。
     *
     * <p>{@code AuthenticationConfiguration} 会自动把我们注入的
     * {@code UserDetailsService} 和 {@code PasswordEncoder} 组装成认证流程，
     * 所以登录接口里只要 {@code authenticationManager.authenticate(...)} 就能完成校验。
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /**
     * 安全过滤器链 —— Spring Security 的核心配置。
     *
     * <p>过滤器链按顺序执行，我们的 JWT 过滤器插在
     * {@code UsernamePasswordAuthenticationFilter} 之前：
     * 先解析 Token 建立身份，再由后面的授权规则判断能不能访问。
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationFilter jwtAuthenticationFilter,
                                                   RestAuthenticationEntryPoint authenticationEntryPoint,
                                                   RestAccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                // 关闭 CSRF：本工程是纯 JSON API，没有浏览器表单自动提交，CSRF 防护用不上；
                // 如果之后做「浏览器 + Session 登录」的管理后台，再考虑打开。
                .csrf(csrf -> csrf.disable())
                // 跨域配置：CORS 规则来自容器里的 CorsConfigurationSource Bean
                .cors(Customizer.withDefaults())
                // 无状态：不要创建 HttpSession
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 授权规则
                .authorizeHttpRequests(auth -> auth
                        // 登录接口公开
                        .requestMatchers("/api/auth/login", "/api/auth/register").permitAll()
                        // 健康检查、H2 控制台公开（生产环境请去掉 H2 控制台）
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/h2-console/**").permitAll()
                        // 接口文档公开（springdoc-openapi 生成的 Swagger UI）
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        // GitHub Webhook 接收端必须放行：GitHub 推送事件时不会带我们的 JWT。
                        // 它的身份验证靠 X-Hub-Signature-256 的 HMAC 签名（在 GithubWebhookService 里校验），
                        // 签名不对的请求会被直接拒绝。
                        .requestMatchers("/api/github/webhook").permitAll()
                        // 浏览器发起的预检请求直接放行
                        .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                        // 其余全部需要登录
                        .anyRequest().authenticated())
                // 认证/授权失败时返回我们自己的 JSON 格式
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                // H2 控制台是 iframe 页面，需要允许同源 frame
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                // 把 JWT 过滤器插到用户名密码过滤器之前
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
