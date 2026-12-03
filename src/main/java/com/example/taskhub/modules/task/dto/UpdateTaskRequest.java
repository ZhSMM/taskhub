package com.example.taskhub.modules.task.dto;

import com.example.taskhub.modules.task.entity.TaskPriority;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 更新任务的请求体。
 *
 * <p>标题、内容为空字符串时视为「不修改该字段」，这样前端可以只提交要改的字段。
 */
public record UpdateTaskRequest(

        @Size(max = 200, message = "任务标题长度不能超过 200")
        String title,

        @Size(max = 2000, message = "任务描述长度不能超过 2000")
        String content,

        TaskPriority priority,

        LocalDateTime dueAt
) {
}
