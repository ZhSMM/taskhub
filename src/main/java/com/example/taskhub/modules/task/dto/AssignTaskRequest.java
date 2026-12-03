package com.example.taskhub.modules.task.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 指派处理人的请求体。
 *
 * @param assigneeId 新的处理人 ID，传 null 表示取消指派
 */
public record AssignTaskRequest(

        @NotNull(message = "处理人不能为空，如需取消指派请使用专门的接口")
        Long assigneeId
) {
}
