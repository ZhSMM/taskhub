package com.example.taskhub.modules.user.repository;

import com.example.taskhub.modules.user.entity.SysUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * 用户表的数据访问接口。
 *
 * <p>在架构中的位置：modules/user 模块的数据层。Service 只依赖这个接口，
 * 不直接写 SQL —— 这就是 Repository 模式的价值：换数据库、换查询方式时 Service 不用动。
 *
 * <p><b>Spring Data 的魔法：</b>接口名就是查询方法。
 * {@code findByUsername} → {@code SELECT * FROM sys_user WHERE username = ?}，
 * {@code existsByUsername} → 查是否存在。复杂的用 {@code @Query} 写 JPQL。
 */
public interface SysUserRepository extends JpaRepository<SysUser, Long>, JpaSpecificationExecutor<SysUser> {

    /** 用户名是否已存在（用于创建时的唯一性校验）。 */
    boolean existsByUsername(String username);

    /**
     * 查用户的同时把角色一起查出来。
     *
     * <p>{@code left join fetch u.roles} 会在同一条 SQL 里用 JOIN 把角色表也带出来，
     * 避免「查 1 个用户 + 再查 N 次角色」的 N+1 问题。
     *
     * <p>注意：{@code join fetch} + {@code @SQLRestriction} 组合时，
     * Hibernate 会把限制条件也加到被 JOIN 的表上，符合预期（不查已删除的角色）。
     */
    @Query("select distinct u from SysUser u left join fetch u.roles where u.username = :username")
    Optional<SysUser> findByUsernameWithRoles(@Param("username") String username);

    /** 同上，按 id 查用户并带出角色。 */
    @Query("select distinct u from SysUser u left join fetch u.roles where u.id = :id")
    Optional<SysUser> findByIdWithRoles(@Param("id") Long id);
}
