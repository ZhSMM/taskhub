package com.example.taskhub.modules.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 新增/修改角色的请求体。
 *
 * <p>{@code @Pattern} 限定角色编码只能是大写字母和下划线 —— 因为它会直接拼成
 * {@code ROLE_ADMIN} 这种权限名，允许任意字符容易出岔子。
 */
public record RoleRequest(

        @NotBlank(message = "角色编码不能为空")
        @Pattern(regexp = "^[A-Z_]{2,50}$", message = "角色编码只能包含大写字母和下划线，长度 2-50")
        String code,

        @NotBlank(message = "角色名称不能为空")
        @Size(max = 50, message = "角色名称长度不能超过 50")
        String name,

        @Size(max = 200, message = "角色描述长度不能超过 200")
        String description
) {
}
