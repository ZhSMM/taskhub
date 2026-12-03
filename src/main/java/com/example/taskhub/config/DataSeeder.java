package com.example.taskhub.config;

import com.example.taskhub.modules.user.entity.SysRole;
import com.example.taskhub.modules.user.entity.SysUser;
import com.example.taskhub.modules.user.repository.SysRoleRepository;
import com.example.taskhub.modules.user.repository.SysUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 演示数据初始化器。
 *
 * <p>在架构中的位置：config 层，属于「工程装配」的一部分。
 *
 * <p><b>为什么要用代码而不是 data.sql 来初始化用户？</b>
 * 因为密码必须用 BCrypt 加密，而 BCrypt 的结果每次都不同（自带随机盐），
 * 没法写死在 SQL 里。这里用代码生成，行为完全可控。
 *
 * <p><b>{@code @Profile("dev")} 的意义：</b>只在开发环境执行。
 * 生产环境绝不能自动创建默认密码的管理员账号——那是经典的安全事故。
 */
@Component
@Profile("dev")
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final SysRoleRepository roleRepository;
    private final SysUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(SysRoleRepository roleRepository,
                      SysUserRepository userRepository,
                      PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 启动完成后执行。
     *
     * <p>每个方法都先判断「是否已存在」，所以重复启动不会产生重复数据
     * （这种写法叫「幂等」）。
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        SysRole adminRole = ensureRole("ADMIN", "管理员", "拥有全部后台权限");
        SysRole userRole = ensureRole("USER", "普通用户", "只能操作自己的任务");

        ensureUser("admin", "超级管理员", "admin@taskhub.dev", adminRole);
        ensureUser("zhangsan", "张三", "zhangsan@taskhub.dev", userRole);
        ensureUser("lisi", "李四", "lisi@taskhub.dev", userRole);

        log.info("演示数据初始化完成：账号 admin / zhangsan / lisi，初始密码均为 123456");
    }

    private SysRole ensureRole(String code, String name, String description) {
        return roleRepository.findByCode(code).orElseGet(() -> {
            SysRole role = new SysRole();
            role.setCode(code);
            role.setName(name);
            role.setDescription(description);
            return roleRepository.save(role);
        });
    }

    private void ensureUser(String username, String nickname, String email, SysRole role) {
        if (userRepository.existsByUsername(username)) {
            return;
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode("123456"));
        user.setNickname(nickname);
        user.setEmail(email);
        user.setStatus(1);
        user.getRoles().add(role);
        userRepository.save(user);
    }
}
