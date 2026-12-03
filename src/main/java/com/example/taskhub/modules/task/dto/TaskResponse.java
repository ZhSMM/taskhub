package com.example.taskhub.modules.task.dto;

import com.example.taskhub.modules.task.entity.TaskPriority;
import com.example.taskhub.modules.task.entity.TaskStatus;

import java.time.LocalDateTime;

/**
 * 任务的返回对象。
 *
 * <p>设计要点：既返回状态枚举（{@code status}，方便前端做逻辑判断），
 * 又返回中文标签（{@code statusLabel}，方便前端直接展示），
 * 省得前端自己维护一份状态中文映射表。
 */
public record TaskResponse(
        Long id,
        String title,
        String content,
        TaskStatus status,
        String statusLabel,
        TaskPriority priority,
        String priorityLabel,
        Long creatorId,
        String creatorName,
        Long assigneeId,
        String assigneeName,
        LocalDateTime dueAt,
        LocalDateTime finishedAt,
        Long commentCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
