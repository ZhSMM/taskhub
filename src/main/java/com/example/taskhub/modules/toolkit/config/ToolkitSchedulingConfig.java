package com.example.taskhub.modules.toolkit.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 异步与定时任务配置。
 *
 * <p>在架构中的位置：modules/toolkit 模块的配置层。
 *
 * <p><b>为什么要单独放一个类：</b>
 * {@code @EnableAsync} 和 {@code @EnableScheduling} 一旦开启就会影响整个应用。
 * 放在独立的 {@code @Configuration} 里（而不是启动类上），
 * 切片测试就不会继承它们，测试上下文也更干净。
 */
@Configuration
@EnableAsync // 开启 @Async
@EnableScheduling // 开启 @Scheduled
public class ToolkitSchedulingConfig {

    /**
     * 异步任务专用线程池。
     *
     * <p><b>为什么不直接用默认线程池：</b>
     * {@code @Async} 默认用的是 {@code SimpleAsyncTaskExecutor}，
     * 它<b>每来一个任务就新建一个线程</b>，高并发下会把机器的线程数打爆。
     * 业务里一定要自己指定一个<b>有界</b>的线程池。
     *
     * <p>参数怎么定：
     * <ul>
     *   <li>corePoolSize：常驻线程数，按 CPU 密集还是 IO 密集来定；</li>
     *   <li>maxPoolSize：最大线程数；</li>
     *   <li>queueCapacity：等待队列长度，队列满了才会创建新线程直到 max；</li>
     *   <li>拒绝策略：默认是 AbortPolicy（直接抛异常），生产环境通常改成「CallerRunsPolicy」
     *       或「丢弃并记录」，让调用方自己承担压力。</li>
     * </ul>
     */
    @Bean("toolkitExecutor")
    public ThreadPoolTaskExecutor toolkitExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("toolkit-async-"); // 线程名前缀，便于在日志里识别
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
