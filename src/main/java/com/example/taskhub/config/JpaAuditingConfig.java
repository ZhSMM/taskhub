package com.example.taskhub.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * JPA 审计配置。
 *
 * <p>在架构中的位置：config 层。
 *
 * <p><b>开启的是什么：</b>让 Spring Data JPA 在 insert/update 时自动填充
 * {@code @CreatedDate} 和 {@code @LastModifiedDate} 标注的字段。
 * 业务代码因此不用（也不会忘记）自己 set 创建时间。
 *
 * <p><b>为什么不写在启动类上：</b>
 * 启动类上的注解会被所有测试切片继承。写切片测试（比如只测 Controller 的
 * {@code @WebMvcTest}）时，JPA 审计会连带把 JPA 元模型拉起来，
 * 而切片里一个实体都没有，于是报
 * {@code IllegalArgumentException: JPA metamodel must not be empty}。
 * 放进独立的 {@code @Configuration} 类后，切片测试不会加载它，问题消失。
 *
 * <p>这是「配置该放在哪」的典型例子：功能开关的粒度要和它的影响范围匹配。
 */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
