package com.example.taskhub.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 登录请求体。
 *
 * <p>在架构中的位置：modules/auth 模块的入参对象。
 */
public record LoginRequest(

        @NotBlank(message = "用户名不能为空")
        String username,

        @NotBlank(message = "密码不能为空")
        @Size(max = 50, message = "密码长度不能超过 50")
        String password
) {
}
