package com.example.taskhub.modules.toolkit.cache;

import com.example.taskhub.modules.user.dto.RoleResponse;
import com.example.taskhub.modules.user.service.RoleService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * 缓存演示服务（Spring Cache + Caffeine）。
 *
 * <p>在架构中的位置：modules/toolkit 模块的业务层。
 *
 * <p><b>解决什么问题：</b>角色数据基本不变，但每次请求都查数据库就是浪费。
 * 加一层缓存，第二次请求直接从内存返回。
 *
 * <p><b>Spring Cache 的三个常用注解：</b>
 * <ul>
 *   <li>{@code @Cacheable} —— 有缓存就返回缓存，没有就执行方法并把结果存起来（读）</li>
 *   <li>{@code @CachePut} —— 总是执行方法，并把结果更新进缓存</li>
 *   <li>{@code @CacheEvict} —— 把缓存删掉（写操作后调用，保证下次读到新数据）</li>
 * </ul>
 *
 * <p><b>实现用的是 Caffeine（本地内存），不是 Redis。</b>
 * 原因：Caffeine 不需要装任何中间件，克隆下来就能跑；
 * 换成 Redis 只需改 {@code spring.cache.type}，代码一行不用动——
 * 这正是「面向接口编程」的价值。
 */
@Service
public class RoleCacheService {

    /** 缓存名字。不同业务用不同名字，避免互相覆盖。 */
    public static final String CACHE_NAME = "roleCache";

    private final RoleService roleService;

    public RoleCacheService(RoleService roleService) {
        this.roleService = roleService;
    }

    /**
     * 查询角色（走缓存）。
     *
     * <p>{@code key = "#id"} 表示用方法参数 id 作为缓存 key。
     * 不写 key 的话默认用「所有参数」的组合做 key，这里只有一个参数，无所谓，
     * 但写出来更清楚。
     */
    @Cacheable(cacheNames = CACHE_NAME, key = "#id")
    public RoleResponse get(Long id) {
        return roleService.get(id);
    }

    /** 清空整个缓存（角色被修改后调用）。 */
    @CacheEvict(cacheNames = CACHE_NAME, allEntries = true)
    public void evictAll() {
        // 方法体是空的，真正的动作由注解完成
    }
}
