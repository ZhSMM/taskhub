package com.example.taskhub.modules.user.controller;

import com.example.taskhub.common.api.Result;
import com.example.taskhub.modules.user.dto.RoleRequest;
import com.example.taskhub.modules.user.dto.RoleResponse;
import com.example.taskhub.modules.user.service.RoleService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色管理接口。
 *
 * <p>在架构中的位置：modules/user 模块的接口层。
 */
@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    /** 角色列表（登录页也要用，普通用户可访问）。 */
    @GetMapping
    public Result<List<RoleResponse>> list() {
        return Result.ok(roleService.list());
    }

    /** 新增角色（仅管理员）。 */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<RoleResponse> create(@Valid @RequestBody RoleRequest request) {
        return Result.ok(roleService.create(request));
    }

    /** 角色详情。 */
    @GetMapping("/{id}")
    public Result<RoleResponse> get(@PathVariable Long id) {
        return Result.ok(roleService.get(id));
    }

    /** 修改角色（仅管理员）。 */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<RoleResponse> update(@PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        return Result.ok(roleService.update(id, request));
    }

    /** 删除角色（仅管理员）。 */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.ok();
    }
}
