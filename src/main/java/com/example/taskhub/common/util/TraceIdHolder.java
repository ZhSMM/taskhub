package com.example.taskhub.common.util;

import org.slf4j.MDC;

/**
 * 追踪 ID 工具：从日志上下文（MDC）里取当前请求的 traceId。
 *
 * <p>MDC 是 SLF4J 提供的「线程绑定日志上下文」——相当于给当前线程贴一张便签，
 * 打印日志时 {@code %X{traceId}} 就会自动把这个便签内容带出来。
 *
 * <p><b>为什么需要 traceId：</b>线上一次请求会打出几十行日志，散落在多个文件里。
 * 有了 traceId，我们就能用 grep 一次把这次请求的所有日志捞出来。
 */
public final class TraceIdHolder {

    /** MDC 中保存追踪 ID 的 key，日志 pattern 里用 %X{traceId} 引用。 */
    public static final String TRACE_ID = "traceId";

    private TraceIdHolder() {
        // 工具类不需要实例化
    }

    /** 取当前请求的 traceId；不在请求线程里时返回 null。 */
    public static String current() {
        return MDC.get(TRACE_ID);
    }
}
