package com.example.taskhub.modules.task.dto;

import java.time.LocalDateTime;

/**
 * 评论的返回对象。
 */
public record TaskCommentResponse(
        Long id,
        Long taskId,
        Long userId,
        String userName,
        String content,
        LocalDateTime createdAt
) {
}
