package com.example.taskhub.common.api;

import com.example.taskhub.common.util.TraceIdHolder;

import java.time.LocalDateTime;

/**
 * 统一响应包装（响应信封）。
 *
 * <p>在架构中的位置：common 层。所有 Controller 一律返回 {@code Result<T>}，
 * 前端就只需要写一套解析逻辑：{@code code == 0} 即成功，{@code data} 就是业务数据。
 *
 * <p>为什么用 record 而不是普通 class：record 是 Java 16+ 的「不可变数据载体」，
 * 编译器自动生成构造器、getter（叫 {@code code()} 而不是 {@code getCode()}）、equals、hashCode。
 * 不可变 = 线程安全 + 不用担心「返回给前端之后被人改了」。
 *
 * @param <T> 业务数据类型
 */
public record Result<T>(int code, String message, T data, LocalDateTime timestamp, String traceId) {

    /** 成功且无返回数据（例如删除操作）。 */
    public static <T> Result<T> ok() {
        return build(ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getMessage(), null);
    }

    /** 成功并携带业务数据。 */
    public static <T> Result<T> ok(T data) {
        return build(ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getMessage(), data);
    }

    /** 失败：用错误码枚举里的默认文案。 */
    public static <T> Result<T> fail(ErrorCode errorCode) {
        return build(errorCode.getCode(), errorCode.getMessage(), null);
    }

    /** 失败：用错误码 + 自定义文案（例如把「用户名已存在」改成「admin 这个名字被占用了」）。 */
    public static <T> Result<T> fail(ErrorCode errorCode, String message) {
        return build(errorCode.getCode(), message, null);
    }

    /** 失败：自定义错误码 + 自定义文案。 */
    public static <T> Result<T> fail(int code, String message) {
        return build(code, message, null);
    }

    /**
     * 统一构造入口：自动补上时间戳和本次请求的 traceId。
     *
     * <p>traceId 来自 {@link TraceIdHolder}（本质是读取日志框架的 MDC），
     * 它和响应头里的 X-Trace-Id、服务端日志里的 traceId 是同一个值，
     * 用户报障时把这个 ID 发给我们，就能精确定位那次请求的全部日志。
     */
    private static <T> Result<T> build(int code, String message, T data) {
        return new Result<>(code, message, data, LocalDateTime.now(), TraceIdHolder.current());
    }
}
