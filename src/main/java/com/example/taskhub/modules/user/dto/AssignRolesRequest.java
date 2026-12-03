package com.example.taskhub.modules.user.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * 给用户分配角色的请求体。
 *
 * @param roleIds 角色 ID 列表。传空列表表示「清空该用户的角色」
 */
public record AssignRolesRequest(

        @NotEmpty(message = "角色列表不能为空")
        List<Long> roleIds
) {
}
