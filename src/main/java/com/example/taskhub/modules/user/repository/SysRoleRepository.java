package com.example.taskhub.modules.user.repository;

import com.example.taskhub.modules.user.entity.SysRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * 角色表的数据访问接口。
 *
 * <p>在架构中的位置：modules/user 模块的数据层。
 */
public interface SysRoleRepository extends JpaRepository<SysRole, Long> {

    /** 角色编码是否已存在。 */
    boolean existsByCode(String code);

    /** 按角色编码查角色（注册时找默认角色、鉴权时找角色都用它）。 */
    Optional<SysRole> findByCode(String code);

    /**
     * 统计某个角色下还有多少（未删除的）用户。
     *
     * <p>用于删除角色前的「引用完整性」检查。
     * 注意 {@code @SQLRestriction("deleted = false")} 会自动作用到被 JOIN 的用户表上，
     * 所以这里统计的是「有效用户数」。
     */
    @Query("select count(u) from SysUser u join u.roles r where r.id = :roleId")
    long countUsersByRoleId(@Param("roleId") Long roleId);
}
