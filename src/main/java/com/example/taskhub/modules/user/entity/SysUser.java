package com.example.taskhub.modules.user.entity;

import com.example.taskhub.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 用户实体，对应数据库表 {@code sys_user}。
 *
 * <p>在架构中的位置：modules/user 模块的数据层。
 *
 * <p><b>几个注解的用法：</b>
 * <ul>
 *   <li>{@code @Entity}：告诉 JPA「这是一个要映射到数据库表的类」。</li>
 *   <li>{@code @Table(name=...)}：指定表名（默认会用类名加下划线，不好看）。</li>
 *   <li>{@code @Column(...)}：指定列名、长度、是否可空、是否唯一。</li>
 *   <li>{@code @SQLRestriction("deleted = false")}：Hibernate 6.3+ 的写法，
 *       给这个实体的<b>所有查询自动加上</b> {@code deleted = false} 条件。
 *       这样业务代码查询时不用每次手写「排除已删除」，也就不会漏。</li>
 * </ul>
 */
@Entity
@Table(name = "sys_user")
@SQLRestriction("deleted = false")
public class SysUser extends BaseEntity {

    /** 登录名，唯一的。 */
    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    /**
     * 密码哈希。字段名特意不叫 {@code password}，
     * 是为了让人一眼看出这里存的是哈希值而不是明文。
     */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    /** 昵称，展示用。 */
    @Column(name = "nickname", length = 50)
    private String nickname;

    @Column(name = "email", length = 100)
    private String email;

    @Column(name = "phone", length = 20)
    private String phone;

    /** 账号状态：1=启用，0=禁用。禁用后不能登录。 */
    @Column(name = "status", nullable = false)
    private Integer status = 1;

    /** 最后一次登录时间。 */
    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    /**
     * 用户拥有的角色：多对多关系。
     *
     * <p>{@code @JoinTable} 指定中间表 {@code sys_user_role} 的结构：
     * {@code user_id} 指向本表主键，{@code role_id} 指向角色表主键。
     *
     * <p>{@code FetchType.LAZY} 表示「用到时才查」。但注意：如果在事务之外访问，
     * 会抛 {@code LazyInitializationException}。所以要么在 {@code @Transactional}
     * 方法里访问，要么用 {@code join fetch} 一次查出来（见 Repository）。
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "sys_user_role",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<SysRole> roles = new LinkedHashSet<>();

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(LocalDateTime lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    public Set<SysRole> getRoles() {
        return roles;
    }

    public void setRoles(Set<SysRole> roles) {
        this.roles = roles;
    }
}
