package com.example.taskhub.modules.user.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.api.PageResult;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.user.dto.AssignRolesRequest;
import com.example.taskhub.modules.user.dto.ChangePasswordRequest;
import com.example.taskhub.modules.user.dto.CreateUserRequest;
import com.example.taskhub.modules.user.dto.UpdateUserRequest;
import com.example.taskhub.modules.user.dto.UpdateUserStatusRequest;
import com.example.taskhub.modules.user.dto.UserResponse;
import com.example.taskhub.modules.user.entity.SysRole;
import com.example.taskhub.modules.user.entity.SysUser;
import com.example.taskhub.modules.user.repository.SysRoleRepository;
import com.example.taskhub.modules.user.repository.SysUserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 用户业务逻辑。
 *
 * <p>在架构中的位置：modules/user 模块的业务层。Controller 只调这里，
 * 这里不出现任何 HTTP 概念（没有 HttpServletRequest，没有 ResponseEntity）。
 *
 * <p><b>{@code @Transactional} 的位置：</b>Service 的方法上，而不是 Controller 上。
 * 事务边界 = 一次业务操作。「修改用户 + 分配角色」是一次操作，就该在一个事务里。
 */
@Service
@Transactional
public class UserService {

    private final SysUserRepository userRepository;
    private final SysRoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(SysUserRepository userRepository,
                       SysRoleRepository roleRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 创建用户。
     *
     * <p>事务保证「查重 + 插入」是一个原子操作：两个人同时用同一个用户名注册，
     * 数据库的唯一索引也会兜底，不会出现两个同名用户。
     */
    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BizException(ErrorCode.USERNAME_EXISTS);
        }

        SysUser user = new SysUser();
        user.setUsername(request.username());
        // 关键：存哈希，不存明文
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setNickname(StringUtils.hasText(request.nickname()) ? request.nickname() : request.username());
        user.setEmail(request.email());
        user.setPhone(request.phone());
        user.setStatus(1); // 默认启用

        if (request.roleIds() != null && !request.roleIds().isEmpty()) {
            user.setRoles(new LinkedHashSet<>(roleRepository.findAllById(request.roleIds())));
        }

        return toResponse(userRepository.save(user));
    }

    /** 查询单个用户。 */
    @Transactional(readOnly = true)
    public UserResponse get(Long id) {
        return toResponse(findUserWithRoles(id));
    }

    /**
     * 分页查询用户。
     *
     * @param keyword 模糊搜索用户名或昵称，可为空
     * @param status  按状态过滤，可为空
     */
    @Transactional(readOnly = true)
    public PageResult<UserResponse> page(String keyword, Integer status, Pageable pageable) {
        Page<SysUser> page = userRepository.findAll(buildFilter(keyword, status), pageable);
        // 知识点：这里逐个用户取 roles 会产生 N+1 查询（1 次查列表 + N 次查角色）。
        //  生产环境可以给 Repository 方法加 @EntityGraph(attributePaths = "roles") 一次取回。
        return PageResult.of(page, this::toResponse);
    }

    /** 更新用户资料（不含密码、用户名、状态）。 */
    public UserResponse update(Long id, UpdateUserRequest request) {
        SysUser user = findUserWithRoles(id);
        if (StringUtils.hasText(request.nickname())) {
            user.setNickname(request.nickname());
        }
        user.setEmail(request.email());
        user.setPhone(request.phone());
        return toResponse(userRepository.save(user));
    }

    /** 修改密码：必须校验旧密码。 */
    public void changePassword(Long id, ChangePasswordRequest request) {
        SysUser user = findUserWithRoles(id);
        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "原密码不正确");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    /** 启用 / 禁用账号。禁用后该用户无法登录。 */
    public UserResponse updateStatus(Long id, UpdateUserStatusRequest request) {
        SysUser user = findUserWithRoles(id);
        user.setStatus(request.status());
        return toResponse(userRepository.save(user));
    }

    /** 给用户重新分配角色（全量覆盖）。 */
    public UserResponse assignRoles(Long id, AssignRolesRequest request) {
        SysUser user = findUserWithRoles(id);
        List<SysRole> roles = roleRepository.findAllById(request.roleIds());
        if (roles.size() != request.roleIds().size()) {
            throw new BizException(ErrorCode.ROLE_NOT_FOUND, "部分角色不存在，请刷新后重试");
        }
        // 全量覆盖：先清空再赋值
        user.getRoles().clear();
        user.getRoles().addAll(roles);
        return toResponse(userRepository.save(user));
    }

    /**
     * 删除用户（逻辑删除）。
     *
     * <p>只把 {@code deleted} 置为 true，数据还在库里，
     * 可以追溯「谁在什么时候删掉了这个账号」。
     */
    public void delete(Long id) {
        SysUser user = findUserWithRoles(id);
        user.setDeleted(Boolean.TRUE);
        userRepository.save(user);
    }

    /** 按用户名查用户（登录、查当前用户时用）。 */
    @Transactional(readOnly = true)
    public SysUser findByUsername(String username) {
        return userRepository.findByUsernameWithRoles(username)
                .orElseThrow(() -> new BizException(ErrorCode.USER_NOT_FOUND));
    }

    /** 记录最后登录时间。 */
    public void touchLogin(Long id) {
        userRepository.findById(id).ifPresent(user -> {
            user.setLastLoginAt(java.time.LocalDateTime.now());
            userRepository.save(user);
        });
    }

    /**
     * 组装动态查询条件。
     *
     * <p>{@link Specification} 是 Spring Data JPA 的「动态查询」方案：
     * 条件有几个就加几个，最终自动拼成一条带 WHERE 的 SQL。
     * 相比为每种组合写一个 Repository 方法，这个更灵活。
     */
    private Specification<SysUser> buildFilter(String keyword, Integer status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("username")), like),
                        cb.like(cb.lower(root.get("nickname")), like)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /** 查不到就抛业务异常（404）。 */
    private SysUser findUserWithRoles(Long id) {
        return userRepository.findByIdWithRoles(id)
                .orElseThrow(() -> new BizException(ErrorCode.USER_NOT_FOUND));
    }

    /** Entity → VO 的转换。 */
    public UserResponse toResponse(SysUser user) {
        List<String> roleCodes = user.getRoles().stream()
                .map(SysRole::getCode)
                .sorted()
                .toList();
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getEmail(),
                user.getPhone(),
                user.getStatus(),
                roleCodes,
                user.getLastLoginAt(),
                user.getCreatedAt(),
                user.getUpdatedAt());
    }
}
