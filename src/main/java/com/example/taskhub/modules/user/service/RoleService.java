package com.example.taskhub.modules.user.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.user.dto.RoleRequest;
import com.example.taskhub.modules.user.dto.RoleResponse;
import com.example.taskhub.modules.user.entity.SysRole;
import com.example.taskhub.modules.user.repository.SysRoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 角色业务逻辑。
 *
 * <p>在架构中的位置：modules/user 模块的业务层。
 */
@Service
@Transactional
public class RoleService {

    private final SysRoleRepository roleRepository;

    public RoleService(SysRoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    /** 角色列表。 */
    @Transactional(readOnly = true)
    public List<RoleResponse> list() {
        return roleRepository.findAll().stream().map(this::toResponse).toList();
    }

    /** 查询单个角色。 */
    @Transactional(readOnly = true)
    public RoleResponse get(Long id) {
        return toResponse(findRole(id));
    }

    /** 新增角色。 */
    public RoleResponse create(RoleRequest request) {
        if (roleRepository.existsByCode(request.code())) {
            throw new BizException(ErrorCode.ROLE_CODE_EXISTS);
        }
        SysRole role = new SysRole();
        role.setCode(request.code());
        role.setName(request.name());
        role.setDescription(request.description());
        return toResponse(roleRepository.save(role));
    }

    /** 修改角色。编码不允许改（改了权限名就全变了）。 */
    public RoleResponse update(Long id, RoleRequest request) {
        SysRole role = findRole(id);
        role.setName(request.name());
        role.setDescription(request.description());
        return toResponse(roleRepository.save(role));
    }

    /**
     * 删除角色。
     *
     * <p>业务规则：角色下面还有用户时不能删 —— 否则那些用户会莫名其妙失去权限，
     * 而且用户表里的关联行会变成「悬空引用」。这种「引用完整性」检查是后台系统常见的一类坑。
     */
    public void delete(Long id) {
        SysRole role = findRole(id);
        long userCount = roleRepository.countUsersByRoleId(id);
        if (userCount > 0) {
            throw new BizException(ErrorCode.ROLE_IN_USE,
                    "该角色下还有 " + userCount + " 个用户，请先解除关联");
        }
        role.setDeleted(Boolean.TRUE);
        roleRepository.save(role);
    }

    private SysRole findRole(Long id) {
        return roleRepository.findById(id)
                .orElseThrow(() -> new BizException(ErrorCode.ROLE_NOT_FOUND));
    }

    private RoleResponse toResponse(SysRole role) {
        return new RoleResponse(
                role.getId(),
                role.getCode(),
                role.getName(),
                role.getDescription(),
                roleRepository.countUsersByRoleId(role.getId()),
                role.getCreatedAt(),
                role.getUpdatedAt());
    }
}
