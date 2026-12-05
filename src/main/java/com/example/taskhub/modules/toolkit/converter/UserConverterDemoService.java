package com.example.taskhub.modules.toolkit.converter;

import com.example.taskhub.modules.user.dto.UserResponse;
import com.example.taskhub.modules.user.entity.SysUser;
import com.example.taskhub.modules.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * MapStruct 转换演示服务。
 *
 * <p>在架构中的位置：modules/toolkit 模块的转换层。
 *
 * <p><b>为什么要多这一层：</b>
 * {@code UserConverter} 是 MapStruct 生成的实现类，它不认识「怎么查数据库」。
 * 把「查数据」和「转数据」分开，转换器就是纯函数式的，好测、好复用。
 *
 * <p><b>为什么方法上要加 {@code @Transactional(readOnly = true)}：</b>
 * {@code SysUser.roles} 是懒加载的，转换时会被访问。
 * 如果这里没有事务，Hibernate 的 Session 已经关闭，就会抛
 * {@code LazyInitializationException}。
 */
@Service
public class UserConverterDemoService {

    private final UserService userService;
    private final UserConverter userConverter;

    public UserConverterDemoService(UserService userService, UserConverter userConverter) {
        this.userService = userService;
        this.userConverter = userConverter;
    }

    /** 查出用户并转换成 VO（转换逻辑由 MapStruct 在编译期生成）。 */
    @Transactional(readOnly = true)
    public UserResponse toResponse(String username) {
        SysUser user = userService.findByUsername(username);
        return userConverter.toResponse(user);
    }
}
