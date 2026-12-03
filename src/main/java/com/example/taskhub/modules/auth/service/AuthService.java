package com.example.taskhub.modules.auth.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.auth.dto.LoginRequest;
import com.example.taskhub.modules.auth.dto.LoginResponse;
import com.example.taskhub.modules.auth.dto.RegisterRequest;
import com.example.taskhub.modules.user.dto.CreateUserRequest;
import com.example.taskhub.modules.user.dto.UserResponse;
import com.example.taskhub.modules.user.entity.SysRole;
import com.example.taskhub.modules.user.repository.SysRoleRepository;
import com.example.taskhub.modules.user.service.UserService;
import com.example.taskhub.security.AppUserDetails;
import com.example.taskhub.security.JwtTokenProvider;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 认证业务逻辑：登录、注册、当前用户。
 *
 * <p>在架构中的位置：modules/auth 模块的业务层。
 *
 * <p><b>登录到底发生了什么（这是最值得弄懂的一段）：</b>
 * <ol>
 *   <li>Controller 把用户名密码交给 {@link AuthenticationManager}；</li>
 *   <li>AuthenticationManager 内部有 DaoAuthenticationProvider，
 *       它会调用我们的 {@code AppUserDetailsService} 查用户，
 *       再用 {@code PasswordEncoder.matches} 比对密码；</li>
 *   <li>密码正确 → 返回一个「已认证」的 Authentication 对象，里面带着角色权限；</li>
 *   <li>密码错误 → 抛 {@link BadCredentialsException}，我们把它翻译成 401。</li>
 * </ol>
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final UserService userService;
    private final SysRoleRepository roleRepository;

    public AuthService(AuthenticationManager authenticationManager,
                       JwtTokenProvider tokenProvider,
                       UserService userService,
                       SysRoleRepository roleRepository) {
        this.authenticationManager = authenticationManager;
        this.tokenProvider = tokenProvider;
        this.userService = userService;
        this.roleRepository = roleRepository;
    }

    /**
     * 登录：校验密码 → 签发 Token。
     */
    @Transactional
    public LoginResponse login(LoginRequest request) {
        Authentication authentication;
        try {
            // 构造「未认证」的认证请求，交给 AuthenticationManager 去校验
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (BadCredentialsException e) {
            // 不区分「用户不存在」和「密码错误」，避免被用来探测哪些用户名存在
            throw new BizException(ErrorCode.BAD_CREDENTIALS);
        } catch (DisabledException e) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }

        AppUserDetails principal = (AppUserDetails) authentication.getPrincipal();
        String token = tokenProvider.generateToken(principal, principal.getRoleCodes());

        // 记录最后登录时间
        userService.touchLogin(principal.getId());

        return new LoginResponse(
                token,
                "Bearer",
                tokenProvider.getExpireSeconds(),
                userService.get(principal.getId()));
    }

    /**
     * 注册：新建用户并自动赋予「普通用户」角色。
     *
     * <p>安全要点：角色由服务端决定，前端不能指定。
     */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        SysRole defaultRole = roleRepository.findByCode("USER")
                .orElseThrow(() -> new BizException(ErrorCode.ROLE_NOT_FOUND, "默认角色未初始化"));

        CreateUserRequest createRequest = new CreateUserRequest(
                request.username(),
                request.password(),
                request.nickname(),
                request.email(),
                request.phone(),
                List.of(defaultRole.getId()));

        return userService.create(createRequest);
    }
}
