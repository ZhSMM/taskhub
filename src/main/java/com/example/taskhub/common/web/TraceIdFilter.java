package com.example.taskhub.common.web;

import com.example.taskhub.common.util.TraceIdHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * 追踪 ID 过滤器：给每个 HTTP 请求分配一个唯一 ID，并放进日志上下文。
 *
 * <p>在架构中的位置：common 层的最外层过滤器，优先级最高（{@code @Order(HIGHEST_PRECEDENCE)}），
 * 也就是说它在 Spring Security 的过滤器链之前执行 —— 这样连「未登录被拒绝」的请求也有 traceId。
 *
 * <p><b>为什么用 OncePerRequestFilter：</b>Spring 的过滤器默认在异步/错误 dispatch 时可能被调用多次，
 * {@code OncePerRequestFilter} 保证同一次请求只执行一次（用请求属性做标记）。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    /** 响应头名称，前端可以把它带上，方便联调时对日志。 */
    public static final String TRACE_ID_HEADER = "X-Trace-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 1) 生成 32 位十六进制字符串（去掉 UUID 里的横线）
        String traceId = UUID.randomUUID().toString().replace("-", "");
        try {
            // 2) 放进 MDC —— 当前线程之后打印的任何日志都会带上它
            MDC.put(TraceIdHolder.TRACE_ID, traceId);
            // 3) 放进请求属性，下游任何地方都能取到
            request.setAttribute(TraceIdHolder.TRACE_ID, traceId);
            // 4) 放进响应头，浏览器 F12 里也能看到
            response.setHeader(TRACE_ID_HEADER, traceId);

            filterChain.doFilter(request, response);
        } finally {
            // 5) 必须清理！线程池会复用线程，不清理会导致下一个请求串到上一个请求的 traceId
            MDC.remove(TraceIdHolder.TRACE_ID);
        }
    }
}
