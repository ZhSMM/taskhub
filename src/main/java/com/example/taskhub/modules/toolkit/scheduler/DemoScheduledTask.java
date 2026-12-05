package com.example.taskhub.modules.toolkit.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 定时任务与异步执行演示。
 *
 * <p>在架构中的位置：modules/toolkit 模块的调度层。
 *
 * <p><b>两个注解的区别：</b>
 * <ul>
 *   <li>{@code @Scheduled} —— <b>定时</b>：按固定频率或 cron 自动触发。
 *       默认用「单线程调度器」，一个任务没跑完，下一次就跳过（所以别在定时任务里做慢操作）。</li>
 *   <li>{@code @Async} —— <b>异步</b>：方法立刻返回，真正的逻辑丢到线程池里执行。
 *       调用方拿不到返回值，也感知不到异常。</li>
 * </ul>
 *
 * <p><b>注意坑：</b>{@code @Async} 和 {@code @Scheduled} 都依赖 Spring 代理，
 * <b>同类内部自调用不生效</b>（this.xxx() 不走代理）。
 */
@Component
public class DemoScheduledTask {

    private static final Logger log = LoggerFactory.getLogger(DemoScheduledTask.class);

    /** 用原子计数器记录执行次数（多线程环境下普通 int 会有竞态）。 */
    private final AtomicInteger heartbeatCount = new AtomicInteger();

    /**
     * 每 30 秒执行一次的心跳任务。
     *
     * <p>{@code fixedDelay} = 上一次<b>执行完</b>后再等 30 秒；
     * {@code fixedRate} = 不管上次执行完没有，每 30 秒就发起一次。
     * 一般用 fixedDelay，避免任务堆叠。
     *
     * <p>{@code initialDelay} = 启动后先等 30 秒再开始，避免和启动流程抢资源。
     */
    @Async("toolkitExecutor") // 丢到 toolkitExecutor 线程池执行，不阻塞调度线程
    @Scheduled(fixedDelay = 30_000, initialDelay = 30_000)
    public void heartbeat() {
        int count = heartbeatCount.incrementAndGet();
        log.info("心跳任务第 {} 次执行，线程={}", count, Thread.currentThread().getName());
    }

    /** 供接口查询执行次数。 */
    public int getHeartbeatCount() {
        return heartbeatCount.get();
    }

    /** 最近一次执行时间（演示用）。 */
    public LocalDateTime getLastHeartbeatAt() {
        return LocalDateTime.now();
    }
}
