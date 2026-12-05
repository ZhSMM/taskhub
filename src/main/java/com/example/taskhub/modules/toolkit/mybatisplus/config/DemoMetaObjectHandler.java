package com.example.taskhub.modules.toolkit.mybatisplus.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 自动填充处理器。
 *
 * <p>在架构中的位置：modules/toolkit 模块的配置层。
 *
 * <p><b>解决什么问题：</b>每张表都要有创建时间、更新时间。
 * 如果每个 insert 都手写 {@code entity.setCreatedAt(LocalDateTime.now())}，
 * 迟早会有人忘。这里统一在框架层填，业务代码不用管。
 *
 * <p><b>和 JPA 的对应关系：</b>JPA 用 {@code @EnableJpaAuditing} + {@code @CreatedDate}，
 * MyBatis-Plus 用 {@code @TableField(fill=...)} + 这个 Handler。两套机制各管各的。
 */
@Component
public class DemoMetaObjectHandler implements MetaObjectHandler {

    /** insert 时填充创建时间和更新时间。 */
    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        // strictInsertFill：只有当字段为 null 且实体上标了对应的 fill 注解时才填，
        // 所以调用方自己指定的值不会被覆盖
        this.strictInsertFill(metaObject, "createdAt", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, now);
    }

    /** update 时只更新「更新时间」。 */
    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
    }
}
