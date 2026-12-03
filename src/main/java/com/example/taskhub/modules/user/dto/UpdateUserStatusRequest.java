package com.example.taskhub.modules.user.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 修改用户状态（启用/禁用）的请求体。
 *
 * @param status 1=启用，0=禁用
 */
public record UpdateUserStatusRequest(

        @NotNull(message = "状态不能为空")
        @Min(value = 0, message = "状态只能是 0（禁用）或 1（启用）")
        @Max(value = 1, message = "状态只能是 0（禁用）或 1（启用）")
        Integer status
) {
}
