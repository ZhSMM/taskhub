package com.example.taskhub.modules.user.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户信息的返回对象（Response VO）。
 *
 * <p>在架构中的位置：modules/user 模块的「出参对象」。
 *
 * <p><b>对比 Entity 看差异：</b>
 * <ul>
 *   <li>没有 {@code passwordHash} —— 密码哈希绝不能出现在响应里；</li>
 *   <li>没有 {@code deleted}、{@code version} —— 那是内部实现细节；</li>
 *   <li>{@code roles} 是角色编码字符串列表，不是实体集合 —— 避免前端拿到一整个对象图；</li>
 *   <li>时间字段统一用 {@link LocalDateTime}，Jackson 会序列化成 ISO 字符串。</li>
 * </ul>
 */
public record UserResponse(
        Long id,
        String username,
        String nickname,
        String email,
        String phone,
        Integer status,
        List<String> roles,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
