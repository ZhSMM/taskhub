package com.example.taskhub.modules.toolkit.mybatisplus.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 插件配置。
 *
 * <p>在架构中的位置：modules/toolkit 模块的配置层。
 *
 * <p><b>什么是「插件」：</b>MyBatis-Plus 允许在 SQL 执行前后插入自定义逻辑，
 * 分页、乐观锁、多租户、防止全表更新等能力都是用插件实现的。
 * <b>插件有顺序要求</b>：多租户 → 动态表名 → 分页 → 乐观锁 → 防全表更新。
 */
@Configuration
public class MybatisPlusConfig {

    /**
     * 注册 MyBatis-Plus 的插件链。
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        // 1) 分页插件：不注册它，selectPage 拿到的会是全表数据
        //    【版本提示】MyBatis-Plus 3.5.9 起，分页插件被拆到了独立模块
        //    mybatis-plus-jsqlparser，缺这个依赖这个类根本不存在
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor();
        // 防止前端传入 size=99999 拖垮数据库
        pagination.setMaxLimit(100L);
        interceptor.addInnerInterceptor(pagination);

        // 2) 乐观锁插件：不注册它，@Version 字段不会参与 update 的 where 条件
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());

        return interceptor;
    }
}
