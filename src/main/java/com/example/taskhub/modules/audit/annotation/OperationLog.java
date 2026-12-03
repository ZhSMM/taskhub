package com.example.taskhub.modules.audit.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解：标在 Controller 方法上，表示「这个操作要记审计日志」。
 *
 * <p>在架构中的位置：modules/audit 模块的注解定义。
 *
 * <p><b>为什么用注解而不是在每个接口里手写保存日志？</b>
 * 手写的话：一是容易漏（新增接口时忘了写），二是日志代码会淹没业务代码。
 * 用注解 + AOP，业务方法一行都不用改。
 *
 * <p>使用示例：
 * <pre>{@code
 * @OperationLog(module = "任务", operation = "创建任务")
 * @PostMapping
 * public Result<TaskResponse> create(...) { ... }
 * }</pre>
 */
@Documented
@Target(ElementType.METHOD) // 只能标在方法上
@Retention(RetentionPolicy.RUNTIME) // 运行时保留，否则 AOP 读不到
public @interface OperationLog {

    /** 所属模块，例如「任务」「用户」。 */
    String module() default "";

    /** 操作说明，例如「创建任务」。 */
    String operation() default "";
}
