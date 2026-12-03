package com.example.taskhub.modules.user.controller;

import com.example.taskhub.common.api.PageQuery;
import com.example.taskhub.common.api.PageResult;
import com.example.taskhub.common.api.Result;
import com.example.taskhub.modules.audit.annotation.OperationLog;
import com.example.taskhub.modules.user.dto.AssignRolesRequest;
import com.example.taskhub.modules.user.dto.ChangePasswordRequest;
import com.example.taskhub.modules.user.dto.CreateUserRequest;
import com.example.taskhub.modules.user.dto.UpdateUserRequest;
import com.example.taskhub.modules.user.dto.UpdateUserStatusRequest;
import com.example.taskhub.modules.user.dto.UserResponse;
import com.example.taskhub.modules.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户管理接口。
 *
 * <p>在架构中的位置：modules/user 模块的接口层。
 *
 * <p><b>Controller 该做的事：</b>
 * <ol>
 *   <li>用 {@code @Valid} 触发参数校验（不合法的请求根本进不到 Service）；</li>
 *   <li>把参数原样传给 Service；</li>
 *   <li>把返回值用 {@code Result} 包一层。</li>
 * </ol>
 * <b>不该做的事：</b>写 if-else 业务判断、直接操作 Repository、返回 Entity。
 *
 * <p><b>{@code @PreAuthorize}：</b>方法级权限控制，方法执行前先检查当前用户有没有对应角色。
 * 这里用的是 URL 级别的粗粒度控制（哪些接口要管理员），更细的权限（谁能改谁）
 * 放在 Service 里判断。
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** 创建用户（仅管理员）。 */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @OperationLog(module = "用户", operation = "创建用户")
    public Result<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        return Result.ok(userService.create(request));
    }

    /** 分页查询用户。 */
    @GetMapping
    public Result<PageResult<UserResponse>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        PageQuery query = PageQuery.of(page, size);
        return Result.ok(userService.page(keyword, status, query.toPageable()));
    }

    /** 查询用户详情。 */
    @GetMapping("/{id}")
    public Result<UserResponse> get(@PathVariable Long id) {
        return Result.ok(userService.get(id));
    }

    /** 更新用户资料。 */
    @PutMapping("/{id}")
    public Result<UserResponse> update(@PathVariable Long id,
                                       @Valid @RequestBody UpdateUserRequest request) {
        return Result.ok(userService.update(id, request));
    }

    /** 修改密码。 */
    @PutMapping("/{id}/password")
    public Result<Void> changePassword(@PathVariable Long id,
                                        @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(id, request);
        return Result.ok();
    }

    /** 启用 / 禁用账号（仅管理员）。 */
    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<UserResponse> updateStatus(@PathVariable Long id,
                                             @Valid @RequestBody UpdateUserStatusRequest request) {
        return Result.ok(userService.updateStatus(id, request));
    }

    /** 给用户分配角色（仅管理员）。 */
    @PutMapping("/{id}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    @OperationLog(module = "用户", operation = "分配角色")
    public Result<UserResponse> assignRoles(@PathVariable Long id,
                                            @Valid @RequestBody AssignRolesRequest request) {
        return Result.ok(userService.assignRoles(id, request));
    }

    /** 删除用户（仅管理员，逻辑删除）。 */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @OperationLog(module = "用户", operation = "删除用户")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok();
    }

    /** 批量查询用户（演示集合查询）。 */
    @PostMapping("/batch")
    public Result<List<UserResponse>> batchGet(@RequestBody List<Long> ids) {
        return Result.ok(ids.stream().map(userService::get).toList());
    }
}
