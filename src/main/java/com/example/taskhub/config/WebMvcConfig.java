package com.example.taskhub.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Web 层配置：跨域（CORS）与分页参数上限。
 *
 * <p>在架构中的位置：config 层。
 *
 * <p><b>CORS 是什么：</b>浏览器的「同源策略」规定，页面只能请求和自己同协议、同域名、同端口的接口。
 * 我们的前端跑在 5173 端口、后端在 8080，属于跨域，浏览器会拦截。
 * 服务端要通过响应头明确告诉浏览器「这几个来源我允许」。
 */
@Configuration
public class WebMvcConfig {

    /**
     * 跨域规则。
     *
     * <p><b>安全提醒：</b>生产环境绝对不要用 {@code allowedOrigins("*")} 配合
     * {@code allowCredentials(true)}——那等于对整个互联网敞开带凭证的接口。
     * 正确做法是在配置里写死允许的前端域名。
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:5173}") String allowedOrigins) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        // 允许前端把 Cookie / Authorization 头带上
        config.setAllowCredentials(true);
        // 预检结果缓存 1 小时，减少 OPTIONS 请求
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
