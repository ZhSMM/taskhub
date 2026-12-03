package com.example.taskhub.modules.user.dto;

import java.time.LocalDateTime;

/**
 * 角色的返回对象。
 *
 * @param userCount 该角色下有多少用户 —— 删除角色前用它判断能不能删
 */
public record RoleResponse(
        Long id,
        String code,
        String name,
        String description,
        Long userCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
