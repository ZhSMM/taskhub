package com.example.taskhub.security;

import com.example.taskhub.modules.user.entity.SysRole;
import com.example.taskhub.modules.user.entity.SysUser;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Spring Security 的「用户视图」：把我们的 {@link SysUser} 实体翻译成 Security 认识的标准结构。
 *
 * <p>在架构中的位置：security 层。Spring Security 不认识我们的业务实体，
 * 它只认识 {@code UserDetails}（用户名 + 密码 + 权限 + 账号是否可用）这个约定好的接口。
 *
 * <p><b>为什么要多这一层：</b>实体是「数据库长什么样」，UserDetails 是「认证需要什么」。
 * 把两者分开，以后换存储方式（比如换成 LDAP）时，Security 部分一行都不用改。
 */
public class AppUserDetails implements UserDetails {

    private final Long id;
    private final String username;
    private final String passwordHash;
    private final boolean enabled;
    private final List<String> roleCodes;

    public AppUserDetails(SysUser user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.passwordHash = user.getPasswordHash();
        // status = 1 表示启用；被禁用的人不允许登录
        this.enabled = Integer.valueOf(1).equals(user.getStatus());
        this.roleCodes = user.getRoles().stream()
                .map(SysRole::getCode)
                .sorted()
                .toList();
    }

    public Long getId() {
        return id;
    }

    /** 返回该用户拥有的角色编码，登录后放进 JWT 里。 */
    public List<String> getRoleCodes() {
        return roleCodes;
    }

    /**
     * 权限集合。Spring Security 用「字符串 + 前缀」表达权限：
     * {@code ROLE_} 前缀表示角色，{@code @PreAuthorize("hasRole('ADMIN')")} 就是在找 {@code ROLE_ADMIN}。
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roleCodes.stream()
                .map(code -> new SimpleGrantedAuthority("ROLE_" + code))
                .collect(Collectors.toList());
    }

    /** 返回的是 BCrypt 哈希，不是明文密码。 */
    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true; // 本工程不处理「账号过期」
    }

    @Override
    public boolean isAccountNonLocked() {
        return true; // 本工程不处理「账号锁定」
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true; // 本工程不处理「密码过期」
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
