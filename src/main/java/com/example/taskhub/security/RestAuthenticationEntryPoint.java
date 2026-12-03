package com.example.taskhub.security;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.api.Result;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 未认证处理器：用户没带 Token 或 Token 失效时，由这里统一返回 401。
 *
 * <p>在架构中的位置：security 层。
 *
 * <p><b>为什么要自定义？</b>Spring Security 默认会返回一个 HTML 登录页或空的 401，
 * 前端拿到的不是我们约定的 JSON 结构。这里改成写回统一的 {@code Result} 格式。
 *
 * <p><b>注意包名：</b>Spring Boot 4 使用 <b>Jackson 3</b>，
 * ObjectMapper 的包名从 {@code com.fasterxml.jackson.databind}
 * 变成了 {@code tools.jackson.databind}。这是 Boot 4 最容易踩的坑之一。
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                objectMapper.writeValueAsString(Result.fail(ErrorCode.UNAUTHORIZED)));
    }
}
