package com.example.taskhub.security;

import com.example.taskhub.modules.user.repository.SysUserRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 根据用户名从数据库里查出用户，交给 Security 做密码比对。
 *
 * <p>在架构中的位置：security 层，被 Spring Security 的认证流程自动调用。
 *
 * <p><b>注意事务：</b>{@code @Transactional(readOnly = true)} 让这次查询在一个只读事务里完成，
 * 并且 Hibernate 的 Session 在整个方法内保持打开 —— 这样方法里访问的懒加载关联（比如角色集合）
 * 才不会报 "LazyInitializationException"。
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final SysUserRepository userRepository;

    public AppUserDetailsService(SysUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AppUserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // findByUsernameWithRoles 里用了 left join fetch，一次把角色也查出来，避免 N+1 查询
        return userRepository.findByUsernameWithRoles(username)
                .map(AppUserDetails::new)
                // 用户不存在时抛这个异常，Spring Security 会转成「用户名或密码错误」
                .orElseThrow(() -> new UsernameNotFoundException("用户不存在: " + username));
    }
}
