package com.example.taskhub.modules.user.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.user.dto.CreateUserRequest;
import com.example.taskhub.modules.user.dto.UserResponse;
import com.example.taskhub.modules.user.entity.SysRole;
import com.example.taskhub.modules.user.entity.SysUser;
import com.example.taskhub.modules.user.repository.SysRoleRepository;
import com.example.taskhub.modules.user.repository.SysUserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户服务的单元测试（Mockito）。
 *
 * <p><b>和上一条测试的区别：</b>这里把 Repository 和 PasswordEncoder 都「假」掉了，
 * 所以测的是纯业务逻辑（重名要报错、密码要加密），不碰数据库，跑得也快。
 *
 * <p><b>Mockito 的三个核心概念：</b>
 * <ul>
 *   <li>{@code @Mock}：造一个假对象，方法默认什么都不做（返回 null / 0）；</li>
 *   <li>{@code when(...).thenReturn(...)}：规定「调用某方法时返回什么」；</li>
 *   <li>{@code verify(...)}：检查「某方法被调用过没有、参数对不对」。</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private SysUserRepository userRepository;

    @Mock
    private SysRoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private CreateUserRequest request(String username) {
        return new CreateUserRequest(username, "123456", "测试", "t@taskhub.dev", "13800000000", List.of());
    }

    @Test
    @DisplayName("创建用户：用户名已存在时抛 409 业务异常，且不落库")
    void createUserThrowsWhenUsernameExists() {
        when(userRepository.existsByUsername("admin")).thenReturn(true);

        assertThatThrownBy(() -> userService.create(request("admin")))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USERNAME_EXISTS);

        // 关键断言：出错了就不能再保存
        verify(userRepository, never()).save(any(SysUser.class));
    }

    @Test
    @DisplayName("创建用户：密码以 BCrypt 哈希保存，绝不存明文")
    void createUserStoresHashedPassword() {
        when(userRepository.existsByUsername("tom")).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("$2a$10$hashedvalue");
        when(userRepository.save(any(SysUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.create(request("tom"));

        verify(passwordEncoder).encode("123456");
        assertThat(response.username()).isEqualTo("tom");
        // 昵称为空时自动用用户名兜底
        assertThat(response.nickname()).isEqualTo("测试");
    }

    @Test
    @DisplayName("查询用户：不存在时抛 404 业务异常")
    void getUserThrowsWhenNotFound() {
        when(userRepository.findByIdWithRoles(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.get(99L))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    @Test
    @DisplayName("修改密码：原密码不对时拒绝修改")
    void changePasswordRejectsWrongOldPassword() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("tom");
        user.setPasswordHash("$2a$10$hashedvalue");
        when(userRepository.findByIdWithRoles(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "$2a$10$hashedvalue")).thenReturn(false);

        var req = new com.example.taskhub.modules.user.dto.ChangePasswordRequest("wrong", "new-password");

        assertThatThrownBy(() -> userService.changePassword(1L, req))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("原密码不正确");
    }

    @Test
    @DisplayName("删除用户：走逻辑删除，只把 deleted 置为 true")
    void deleteUserIsLogical() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("tom");
        when(userRepository.findByIdWithRoles(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(SysUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        userService.delete(1L);

        assertThat(user.getDeleted()).isTrue();
        // 角色集合为空时不会去查角色表
        verify(roleRepository, never()).findAllById(any());
        assertThat(user.getRoles()).isEmpty();
    }

    @Test
    @DisplayName("实体转 VO：角色集合被转成角色编码字符串列表")
    void toResponseMapsRolesToCodes() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("tom");
        SysRole role = new SysRole();
        role.setCode("ADMIN");
        user.getRoles().add(role);

        UserResponse response = userService.toResponse(user);

        assertThat(response.roles()).containsExactly("ADMIN");
    }
}
