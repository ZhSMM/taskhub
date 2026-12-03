package com.example.taskhub.modules.task.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 新增评论的请求体。
 */
public record TaskCommentRequest(

        @NotBlank(message = "评论内容不能为空")
        @Size(max = 1000, message = "评论内容长度不能超过 1000")
        String content
) {
}
