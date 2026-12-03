package com.example.taskhub.modules.task.dto;

import com.example.taskhub.modules.task.entity.TaskStatus;
import jakarta.validation.constraints.NotNull;

/**
 * 变更任务状态的请求体。
 *
 * @param status 目标状态，合法性由 {@code TaskStatusMachine} 校验
 */
public record ChangeTaskStatusRequest(

        @NotNull(message = "目标状态不能为空")
        TaskStatus status
) {
}
