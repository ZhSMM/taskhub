package com.example.taskhub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * TaskHub 启动类。
 *
 * <p>在架构中的位置：整个工程的「入口」。Spring Boot 启动时会：
 * <ol>
 *   <li>扫描本类所在包 {@code com.example.taskhub} 及其所有子包，找出 {@code @Component}、
 *       {@code @Service}、{@code @Repository}、{@code @Controller} 标注的类并创建成 Bean（组件扫描）；</li>
 *   <li>根据 classpath 上有哪些 starter，自动装配数据库连接池、实体管理器、Spring MVC、Security 等（自动配置）；</li>
 *   <li>启动内嵌 Tomcat，监听 8080 端口。</li>
 * </ol>
 *
 * <p><b>为什么启动类必须放在根包：</b>组件扫描以启动类所在包为起点向下扫描。
 * 如果启动类放在 {@code com.example.taskhub.modules} 下，{@code common} 包里的 Bean 就扫不到。
 *
 * <p><b>为什么这里没有 {@code @EnableJpaAuditing}：</b>
 * 它被放到了 {@code config/JpaAuditingConfig} 里。原因是：写在启动类上时，
 * 任何切片测试（例如只测 Controller 的 {@code @WebMvcTest}）也会被迫加载 JPA 元模型，
 * 而切片里根本没有实体，最终报 "JPA metamodel must not be empty"。
 * 把它放进独立的 {@code @Configuration} 类，切片测试就不会扫到它。
 *
 * <p>用到的 Spring Boot API：{@code @SpringBootApplication}（= @SpringBootConfiguration
 * + @EnableAutoConfiguration + @ComponentScan 三合一）。
 */
@SpringBootApplication
public class TaskHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskHubApplication.class, args);
    }
}
