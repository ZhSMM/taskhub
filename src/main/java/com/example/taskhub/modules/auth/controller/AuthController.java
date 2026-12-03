package com.example.taskhub.modules.auth.controller;

import com.example.taskhub.common.api.Result;
import com.example.taskhub.modules.auth.dto.LoginRequest;
import com.example.taskhub.modules.auth.dto.LoginResponse;
import com.example.taskhub.modules.auth.dto.RegisterRequest;
import com.example.taskhub.modules.auth.service.AuthService;
import com.example.taskhub.modules.user.dto.UserResponse;
import com.example.taskhub.modules.user.entity.SysUser;
import com.example.taskhub.modules.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：登录、注册、当前用户、登出。
 *
 * <p>在架构中的位置：modules/auth 模块的接口层。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    /** 登录，返回 Token。 */
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    /** 注册（公开接口，只能拿到普通用户角色）。 */
    @PostMapping("/register")
    public Result<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    /**
     * 获取当前登录用户。
     *
     * <p>{@code Authentication} 参数是 Spring Security 自动注入的：
     * 它就是 JWT 过滤器解析出来的「当前用户身份」。
     * 用它而不是让前端再传一个 userId，可以避免「改个参数就能查别人数据」的问题。
     */
    @GetMapping("/me")
    public Result<UserResponse> me(Authentication authentication) {
        SysUser user = userService.findByUsername(authentication.getName());
        return Result.ok(userService.toResponse(user));
    }

    /**
     * 登出。
     *
     * <p>本工程是无状态的 JWT 方案，服务端不保存会话，所以「登出」只需要：
     * 前端把 Token 删掉；服务端记一条审计日志。
     * 如果要求「Token 立即失效」，需要引入黑名单（Redis）或改用短 Token + Refresh Token 方案。
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.ok();
    }
}
