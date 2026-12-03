package com.example.taskhub.common.exception;

import com.example.taskhub.common.api.ErrorCode;

/**
 * 业务异常：Service 层「主动抛出的、表示业务规则不满足」的异常。
 *
 * <p>在架构中的位置：common 层，被 {@code GlobalExceptionHandler} 统一捕获，
 * 转成带业务错误码的 JSON 响应（而不是一段堆栈）。
 *
 * <p><b>关键设计：Service 里不允许出现 HTTP 概念。</b>
 * 不要写 {@code throw new ResponseStatusException(HttpStatus.NOT_FOUND, "...")}，
 * 因为那会让 Service 与 Web 层耦合，Service 就没法被定时任务、MQ 消费者复用了。
 * Service 只说「用户不存在」，由 Web 层决定用 404 还是别的状态码。
 */
public class BizException extends RuntimeException {

    /** 业务错误码，决定前端拿到什么 code。 */
    private final ErrorCode errorCode;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
