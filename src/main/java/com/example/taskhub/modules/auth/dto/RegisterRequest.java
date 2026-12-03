package com.example.taskhub.modules.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 注册请求体。
 *
 * <p>注意这里<b>没有</b> roleIds —— 注册的人不能自己给自己要管理员角色，
 * 否则任何人都能注册成管理员，这是一类非常典型的越权漏洞。
 */
public record RegisterRequest(

        @NotBlank(message = "用户名不能为空")
        @Size(min = 3, max = 50, message = "用户名长度必须在 3 到 50 之间")
        String username,

        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 50, message = "密码长度必须在 6 到 50 之间")
        String password,

        @Size(max = 50, message = "昵称长度不能超过 50")
        String nickname,

        @Email(message = "邮箱格式不正确")
        String email,

        @Size(max = 20, message = "手机号长度不能超过 20")
        String phone
) {
}
