package com.example.taskhub.modules.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 创建用户的请求体。
 *
 * <p>在架构中的位置：modules/user 模块的「入参对象」（Request DTO）。
 *
 * <p><b>为什么要专门定义 DTO，而不是直接用 Entity 接收？</b>
 * <ul>
 *   <li>Entity 里可能有 {@code passwordHash}、{@code version}、{@code deleted} 这些字段，
 *       直接接收就等于允许前端传这些字段，是安全隐患；</li>
 *   <li>Entity 加一个「对外展示用」的字段就会污染数据库结构；</li>
 *   <li>DTO 上可以挂校验注解，Entity 上挂校验注解属于把「接口约束」和「存储约束」混在一起。</li>
 * </ul>
 *
 * <p>校验注解上的 {@code message} 就是前端收到的错误提示，写清楚一点。
 */
public record CreateUserRequest(

        @NotBlank(message = "用户名不能为空")
        @Size(min = 3, max = 50, message = "用户名长度必须在 3 到 50 之间")
        String username,

        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 50, message = "密码长度必须在 6 到 50 之间")
        String password,

        @Size(max = 50, message = "昵称长度不能超过 50")
        String nickname,

        @Email(message = "邮箱格式不正确")
        @Size(max = 100, message = "邮箱长度不能超过 100")
        String email,

        @Size(max = 20, message = "手机号长度不能超过 20")
        String phone,

        /** 要分配的角色 ID 列表，可以为空（新建用户默认没有任何角色）。 */
        List<Long> roleIds
) {
}
