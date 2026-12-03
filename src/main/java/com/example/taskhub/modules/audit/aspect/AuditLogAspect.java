package com.example.taskhub.modules.audit.aspect;

import com.example.taskhub.modules.audit.annotation.OperationLog;
import com.example.taskhub.modules.audit.entity.SysAuditLog;
import com.example.taskhub.modules.audit.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

/**
 * 操作日志切面：给标了 {@link OperationLog} 的方法自动写审计日志。
 *
 * <p>在架构中的位置：modules/audit 模块的切面层，是 Spring AOP 的典型应用。
 *
 * <p><b>AOP 三个核心概念：</b>
 * <ul>
 *   <li><b>切点（Pointcut）</b>：切在哪。这里是「所有带 {@code @OperationLog} 注解的方法」。</li>
 *   <li><b>通知（Advice）</b>：切面做什么。这里是「环绕通知」——包住原方法，
 *       前面记开始时间，后面记耗时和结果。</li>
 *   <li><b>连接点（Join Point）</b>：可以被切的地方。Spring AOP 里就是 Spring 管理的 Bean 方法。</li>
 * </ul>
 *
 * <p><b>为什么用 {@code @Around} 而不是 {@code @AfterReturning}：</b>
 * 我们既要知道成功也要知道失败，还要统计耗时，所以要在方法前后都做事。
 */
@Aspect
@Component
public class AuditLogAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditLogAspect.class);

    /** 不记录进日志的参数名（避免把密码写进日志）。 */
    private static final String[] SENSITIVE_KEYS = {"password", "oldPassword", "newPassword", "token"};

    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public AuditLogAspect(AuditLogService auditLogService, ObjectMapper objectMapper) {
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper;
    }

    /**
     * 环绕通知：{@code @Around} 的参数里第一个是被拦截的方法。
     */
    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint joinPoint, OperationLog operationLog) throws Throwable {
        long start = System.currentTimeMillis();
        Throwable failure = null;
        try {
            // 真正执行目标方法
            return joinPoint.proceed();
        } catch (Throwable t) {
            failure = t;
            throw t; // 异常必须原样抛出去，不能被切面吞掉
        } finally {
            try {
                record(joinPoint, operationLog, start, failure);
            } catch (Exception e) {
                // 写日志失败不能影响主业务流程，否则审计成了单点故障
                log.error("记录操作日志失败", e);
            }
        }
    }

    /** 组装并保存日志。 */
    private void record(ProceedingJoinPoint joinPoint, OperationLog operationLog,
                        long start, Throwable failure) {
        SysAuditLog auditLog = new SysAuditLog();

        // 1) 操作人：从安全上下文里取当前登录用户
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            auditLog.setUsername(authentication.getName());
        }

        // 2) 请求信息：从当前线程的请求上下文里取
        HttpServletRequest request = currentRequest();
        if (request != null) {
            auditLog.setMethod(request.getMethod());
            auditLog.setUri(request.getRequestURI());
            auditLog.setIp(clientIp(request));
        }

        // 3) 注解上的描述
        auditLog.setModule(operationLog.module());
        auditLog.setOperation(operationLog.operation());

        // 4) 请求参数（脱敏）
        auditLog.setParams(serializeArgs(joinPoint.getArgs()));

        // 5) 结果与耗时
        auditLog.setResult(failure == null ? "SUCCESS" : "FAIL");
        auditLog.setDurationMs(System.currentTimeMillis() - start);

        auditLogService.save(auditLog);
    }

    /** 取当前线程的 HttpServletRequest（定时任务等非 Web 场景会返回 null）。 */
    private HttpServletRequest currentRequest() {
        var attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletRequestAttributes) {
            return servletRequestAttributes.getRequest();
        }
        return null;
    }

    /** 取客户端 IP。经过 Nginx 转发时优先取 X-Forwarded-For 的第一个地址。 */
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    /**
     * 把方法参数序列化成 JSON 字符串。
     *
     * <p>安全处理：参数名里带 password / token 的直接替换成 {@code ***}，
     * 绝不能把密码原文写进日志。
     */
    private String serializeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return null;
        }
        try {
            String json = objectMapper.writeValueAsString(args);
            String masked = json;
            for (String key : SENSITIVE_KEYS) {
                masked = masked.replaceAll("(?i)\"" + key + "\"\\s*:\\s*\"[^\"]*\"",
                        "\"" + key + "\":\"***\"");
            }
            return masked.length() > 2000 ? masked.substring(0, 2000) + "..." : masked;
        } catch (Exception e) {
            return Arrays.toString(args).substring(0, Math.min(500, Arrays.toString(args).length()));
        }
    }
}
