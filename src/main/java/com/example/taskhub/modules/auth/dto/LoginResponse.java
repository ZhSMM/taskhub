package com.example.taskhub.modules.auth.dto;

import com.example.taskhub.modules.user.dto.UserResponse;

/**
 * 登录响应体。
 *
 * @param token       JWT 令牌，之后每次请求都要带上：{@code Authorization: Bearer <token>}
 * @param tokenType   令牌类型，固定是 {@code Bearer}
 * @param expiresIn   有效期（秒），前端可以在过期前主动刷新
 * @param user        当前登录用户的基本信息
 */
public record LoginResponse(
        String token,
        String tokenType,
        long expiresIn,
        UserResponse user
) {
}
