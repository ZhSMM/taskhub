package com.example.taskhub.security;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.api.Result;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 无权限处理器：用户已登录，但没有执行该操作的权限（对应 403）。
 *
 * <p>在架构中的位置：security 层。
 *
 * <p><b>401 和 403 的区别（面试常问）：</b>
 * <ul>
 *   <li>401 Unauthorized —— 我不知道你是谁（没登录 / Token 过期）</li>
 *   <li>403 Forbidden —— 我知道你是谁，但你不能做这件事（角色不对）</li>
 * </ul>
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public RestAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                objectMapper.writeValueAsString(Result.fail(ErrorCode.FORBIDDEN)));
    }
}
