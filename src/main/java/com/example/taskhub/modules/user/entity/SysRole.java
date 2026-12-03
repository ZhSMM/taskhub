package com.example.taskhub.modules.user.entity;

import com.example.taskhub.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLRestriction;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 角色实体，对应数据库表 {@code sys_role}。
 *
 * <p>在架构中的位置：modules/user 模块的数据层（角色和用户放在同一个模块，
 * 因为它们强相关——角色是「给用户用的」，拆开反而割裂）。
 *
 * <p><b>关系方向：</b>用户侧写了 {@code @JoinTable}，那它就是关系的「 owning side（拥有方）」；
 * 角色侧用 {@code mappedBy = "roles"} 指回去，只读不写。
 * 增删用户和角色的关系，只在用户那边操作。
 */
@Entity
@Table(name = "sys_role")
@SQLRestriction("deleted = false")
public class SysRole extends BaseEntity {

    /**
     * 角色编码，例如 ADMIN、USER。
     * 它会拼成 Spring Security 的权限名 {@code ROLE_ADMIN}，
     * 所以必须唯一，而且改代码时要用它。
     */
    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    /** 角色名称，例如「管理员」，展示用。 */
    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "description", length = 200)
    private String description;

    /** 拥有该角色的用户（反向关联，只读）。 */
    @ManyToMany(mappedBy = "roles", fetch = FetchType.LAZY)
    private Set<SysUser> users = new LinkedHashSet<>();

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<SysUser> getUsers() {
        return users;
    }
}
