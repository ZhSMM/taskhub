package com.example.taskhub.modules.task.dto;

import com.example.taskhub.modules.task.entity.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 创建任务的请求体。
 *
 * <p>注意<b>没有</b> status 字段：新建任务的状态一定是 TODO，
 * 让前端传状态等于允许绕过状态机（比如一上来就 DONE）。
 */
public record CreateTaskRequest(

        @NotBlank(message = "任务标题不能为空")
        @Size(max = 200, message = "任务标题长度不能超过 200")
        String title,

        @Size(max = 2000, message = "任务描述长度不能超过 2000")
        String content,

        /** 优先级，可为空，默认 MEDIUM。 */
        TaskPriority priority,

        /** 处理人 ID，可为空（创建后由别人指派）。 */
        Long assigneeId,

        /** 截止时间，可为空。 */
        LocalDateTime dueAt
) {
}
