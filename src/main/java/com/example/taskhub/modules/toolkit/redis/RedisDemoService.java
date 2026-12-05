package com.example.taskhub.modules.toolkit.redis;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Redis 演示服务（Spring Data Redis）。
 *
 * <p>在架构中的位置：modules/toolkit 模块的业务层。
 *
 * <p><b>Redis 是什么：</b>内存里的键值数据库，毫秒级读写，常用于
 * 缓存、分布式锁、计数器和消息队列。
 *
 * <p><b>本机没装 Redis 也能启动：</b>Spring 的连接是懒加载的，
 * 只有真正调用下面方法时才会尝试连接。所以为了不让本地环境直接崩掉，
 * 这里把异常兜住并返回提示。生产环境请用 {@code REDIS_HOST} 环境变量指向真实实例。
 */
@Service
public class RedisDemoService {

    private static final Logger log = LoggerFactory.getLogger(RedisDemoService.class);

    private final StringRedisTemplate redisTemplate;

    public RedisDemoService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /** 写入一个带过期时间的键值对。 */
    public Map<String, Object> set(String key, String value, long ttlSeconds) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            redisTemplate.opsForValue().set(key, value, Duration.ofSeconds(ttlSeconds));
            result.put("操作", "SET");
            result.put("key", key);
            result.put("value", value);
            result.put("过期时间(秒)", ttlSeconds);
            result.put("状态", "成功");
        } catch (Exception e) {
            log.warn("Redis 不可用: {}", e.getMessage());
            result.put("状态", "Redis 不可用（本地未启动 Redis 时属正常现象）");
            result.put("原因", e.getClass().getSimpleName());
            result.put("提示", "启动 Redis 后重试，或改用 Caffeine 本地缓存演示");
        }
        return result;
    }

    /** 读取一个键。 */
    public Map<String, Object> get(String key) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            String value = redisTemplate.opsForValue().get(key);
            result.put("操作", "GET");
            result.put("key", key);
            result.put("value", value);
            result.put("状态", value == null ? "键不存在" : "成功");
        } catch (Exception e) {
            log.warn("Redis 不可用: {}", e.getMessage());
            result.put("状态", "Redis 不可用（本地未启动 Redis 时属正常现象）");
            result.put("原因", e.getClass().getSimpleName());
        }
        return result;
    }
}
