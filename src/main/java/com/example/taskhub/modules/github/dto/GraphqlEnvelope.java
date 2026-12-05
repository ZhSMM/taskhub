package com.example.taskhub.modules.github.dto;

import java.time.Instant;
import java.util.List;

/**
 * GraphQL 查询结果的通用信封。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * <p><b>GraphQL 和 REST 最大的不同：</b>
 * REST 出错时返回 HTTP 4xx/5xx；<b>GraphQL 永远返回 HTTP 200</b>，
 * 真正的错误放在响应体的 {@code errors} 数组里。
 * 所以客户端必须<b>同时检查两个地方</b>，只看 HTTP 状态码会把失败当成功。
 *
 * @param data   数据部分
 * @param errors 错误列表（为空表示成功）
 */
public record GraphqlEnvelope<T>(T data, List<GraphqlError> errors) {

    /**
     * GraphQL 错误。
     *
     * @param message 错误描述
     * @param type    错误类型
     */
    public record GraphqlError(String message, String type) {
    }
}
