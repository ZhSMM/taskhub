package com.example.taskhub.modules.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 修改密码的请求体。
 *
 * <p>需要传旧密码，是为了让「拿到你 Token 的人」也不能直接改你的密码。
 */
public record ChangePasswordRequest(

        @NotBlank(message = "原密码不能为空")
        String oldPassword,

        @NotBlank(message = "新密码不能为空")
        @Size(min = 6, max = 50, message = "新密码长度必须在 6 到 50 之间")
        String newPassword
) {
}
