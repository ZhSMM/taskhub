package com.example.taskhub.common.exception;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.api.Result;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器：把各种异常统一翻译成「统一响应格式 + 合适的 HTTP 状态码」。
 *
 * <p>在架构中的位置：common 层最外层。{@code @RestControllerAdvice} 相当于
 * 「全局异常处理器」——任何 Controller 抛出的异常都会先经过这里，
 * 而不是把 Spring 默认的 500 页面或堆栈直接甩给前端。
 *
 * <p><b>为什么要分这么多方法：</b>不同异常需要不同的 HTTP 状态码。
 * 参数错返回 400、没登录返回 401、没权限返回 403、资源不存在返回 404、
 * 状态冲突返回 409、服务端出错返回 500。状态码给机器看，{@code code/message} 给人看。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 业务异常：Service 里主动抛出的「规则不满足」。
     * 这是最常见、也是最重要的一个分支。
     */
    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Void>> handleBizException(BizException e) {
        log.warn("业务异常: code={}, message={}", e.getErrorCode().getCode(), e.getMessage());
        return ResponseEntity.status(statusOf(e.getErrorCode()))
                .body(Result.fail(e.getErrorCode(), e.getMessage()));
    }

    /**
     * 参数校验异常：DTO 上写了 {@code @Valid} 且校验不通过时抛出。
     * 例：{@code @NotBlank(message = "用户名不能为空")} 没通过。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidation(MethodArgumentNotValidException e) {
        // 把每个字段的错误信息拼成一句话，方便前端直接展示
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；"));
        log.warn("参数校验失败: {}", message);
        return ResponseEntity.badRequest()
                .body(Result.fail(ErrorCode.PARAM_INVALID, message));
    }

    /** 方法参数上的约束校验失败（例：{@code @RequestParam @Min(1) int page}）。 */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraintViolation(ConstraintViolationException e) {
        String message = e.getConstraintViolations().stream()
                .map(v -> v.getMessage())
                .collect(Collectors.joining("；"));
        log.warn("参数约束校验失败: {}", message);
        return ResponseEntity.badRequest()
                .body(Result.fail(ErrorCode.PARAM_INVALID, message));
    }

    /** 请求体不是合法 JSON（比如少了一个逗号），返回 400 而不是 500。 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleNotReadable(HttpMessageNotReadableException e) {
        log.warn("请求体格式错误: {}", e.getMessage());
        return ResponseEntity.badRequest()
                .body(Result.fail(ErrorCode.PARAM_INVALID, "请求体格式错误，请检查 JSON 是否合法"));
    }

    /** 已登录但权限不足（例如用普通用户去调管理员接口）。 */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Result<Void>> handleAccessDenied(AccessDeniedException e) {
        log.warn("权限不足: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Result.fail(ErrorCode.FORBIDDEN));
    }

    /** 认证失败（一般由 Security 的过滤器链拦截并交给 EntryPoint 处理，走到这里是兜底）。 */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Result<Void>> handleAuthentication(AuthenticationException e) {
        log.warn("认证失败: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Result.fail(ErrorCode.UNAUTHORIZED));
    }

    /** 访问了不存在的 URL。 */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Result<Void>> handleNoResource(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Result.fail(40400, "接口不存在: " + e.getResourcePath()));
    }

    /**
     * 乐观锁冲突：两个人同时改同一条数据，后提交的那个会被 Hibernate 拒绝。
     * 返回 409 + 明确提示，让前端提示用户「刷新后重试」而不是报 500。
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Result<Void>> handleOptimisticLock(OptimisticLockingFailureException e) {
        log.warn("乐观锁冲突: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Result.fail(ErrorCode.TASK_CONCURRENT_MODIFIED));
    }

    /**
     * 兜底分支：所有没被上面捕获的异常都会走这里。
     *
     * <p><b>关键安全点：</b>绝不能把 {@code e.getMessage()} 或堆栈直接返回给前端——
     * 那会泄露数据库结构、文件路径等内部信息。正确做法是：服务端日志记录完整堆栈，
     * 响应里只给一个 traceId，用户报障时凭 traceId 找我们查日志。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleException(Exception e) {
        log.error("系统异常", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(ErrorCode.INTERNAL_ERROR));
    }

    /** 业务错误码 → HTTP 状态码的映射表。 */
    private HttpStatus statusOf(ErrorCode errorCode) {
        int code = errorCode.getCode();
        if (code >= 50000) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        if (code >= 40900) {
            return HttpStatus.CONFLICT;
        }
        if (code >= 40400) {
            return HttpStatus.NOT_FOUND;
        }
        if (code >= 40300) {
            return HttpStatus.FORBIDDEN;
        }
        if (code >= 40100) {
            return HttpStatus.UNAUTHORIZED;
        }
        if (code >= 40000) {
            return HttpStatus.BAD_REQUEST;
        }
        return HttpStatus.OK;
    }
}
