package com.example.taskhub.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * JWT 认证过滤器：每个请求进来，先看看有没有 Token，有就把用户身份放进安全上下文。
 *
 * <p>在架构中的位置：security 层，注册在 Spring Security 过滤器链里
 * {@code UsernamePasswordAuthenticationFilter} 之前（见 SecurityConfig）。
 *
 * <p><b>核心概念：SecurityContext（安全上下文）</b>
 * 它是「当前线程正在处理的用户是谁、有什么权限」的容器，由 {@code SecurityContextHolder} 持有。
 * 过滤器把身份塞进去之后，后面的 Controller/Service 就能通过
 * {@code @AuthenticationPrincipal} 或 {@code SecurityContextHolder} 拿到当前用户，
 * 完全不需要自己解析 Token。
 *
 * <p><b>为什么放在 OncePerRequestFilter：</b>保证一次请求只执行一次。
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    /** 请求头中 Token 的字段名。 */
    private static final String HEADER_AUTHORIZATION = "Authorization";

    /** Token 的前缀，标准写法是 {@code Authorization: Bearer xxx}。 */
    private static final String PREFIX_BEARER = "Bearer ";

    private final JwtTokenProvider tokenProvider;

    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider) {
        this.tokenProvider = tokenProvider;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String token = resolveToken(request);

        // 条件一：请求带了 Token；条件二：本次请求还没有认证过
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            if (tokenProvider.validateToken(token)) {
                try {
                    String username = tokenProvider.getUsername(token);
                    List<String> roles = tokenProvider.getRoles(token);

                    // 把角色转成 Security 认识的权限对象
                    List<SimpleGrantedAuthority> authorities = roles.stream()
                            .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                            .toList();

                    // 构造「已认证」的标记。第二个参数 credentials 传 null：
                    // 我们后面不再需要密码了，Security 会认为「凭据已被信任」
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(username, null, authorities);
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // 放进安全上下文，后面的代码就能拿到「当前用户是谁」
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                } catch (Exception e) {
                    // Token 解析异常不能让请求直接崩掉，交给后面的授权规则去拒绝
                    log.warn("JWT 解析失败: {}", e.getMessage());
                }
            } else {
                log.debug("JWT 无效或已过期");
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 从请求头里取出 Token。
     * 没带或者格式不对就返回 null（表示「这次请求没有携带身份信息」）。
     */
    private String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader(HEADER_AUTHORIZATION);
        if (bearer != null && bearer.startsWith(PREFIX_BEARER)) {
            return bearer.substring(PREFIX_BEARER.length()).trim();
        }
        return null;
    }
}
