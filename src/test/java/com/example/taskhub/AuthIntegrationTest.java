package com.example.taskhub;

import com.example.taskhub.modules.user.entity.SysRole;
import com.example.taskhub.modules.user.entity.SysUser;
import com.example.taskhub.modules.user.repository.SysRoleRepository;
import com.example.taskhub.modules.user.repository.SysUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 认证接口的集成测试：打通「Controller → Service → Security → JPA → 数据库」全链路。
 *
 * <p><b>和单元测试的区别：</b>
 * 单元测试把依赖都换成假的，只验证逻辑；集成测试启动整个 Spring 上下文，
 * 用真实的 H2 内存库 + 真实的 Flyway 建表 + 真实的 Security 过滤链，
 * 验证的是「整个系统拼起来能不能跑」。慢，但能抓到单元测试抓不到的问题
 * （比如 Security 配置写错、Flyway 脚本和实体对不上）。
 *
 * <p><b>Boot 4 注意点：</b>
 * {@code @SpringBootTest} 默认<b>不会</b>自动装配 MockMvc 了，
 * 必须显式加上 {@code @AutoConfigureMockMvc}。
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SysUserRepository userRepository;

    @Autowired
    private SysRoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void prepareUser() {
        SysRole role = roleRepository.findByCode("USER").orElseGet(() -> {
            SysRole newRole = new SysRole();
            newRole.setCode("USER");
            newRole.setName("普通用户");
            newRole.setDescription("集成测试用");
            return roleRepository.save(newRole);
        });

        if (!userRepository.existsByUsername("tester")) {
            SysUser user = new SysUser();
            user.setUsername("tester");
            user.setPasswordHash(passwordEncoder.encode("123456"));
            user.setNickname("集成测试用户");
            user.setStatus(1);
            user.getRoles().add(role);
            userRepository.save(user);
        }
    }

    @Test
    @DisplayName("登录成功：返回 Token 和用户信息")
    void loginSucceeds() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("""
                                {"username":"tester","password":"123456"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.user.username").value("tester"))
                .andExpect(jsonPath("$.data.user.roles[0]").value("USER"))
                // 密码哈希绝不能出现在响应里
                .andExpect(jsonPath("$.data.user.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("登录失败：密码错误返回 401 和业务错误码")
    void loginFailsWithWrongPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("""
                                {"username":"tester","password":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101))
                .andExpect(jsonPath("$.message").value("用户名或密码错误"));
    }

    @Test
    @DisplayName("未带 Token 访问受保护接口：返回 401 且是统一 JSON 格式")
    void protectedEndpointRequiresToken() throws Exception {
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40100))
                .andExpect(jsonPath("$.message").value("未登录或登录已过期，请重新登录"));
    }

    @Test
    @DisplayName("带合法 Token 访问受保护接口：放行")
    void protectedEndpointAcceptsValidToken() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    @DisplayName("伪造的 Token：返回 401")
    void forgedTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer eyJhbGciOiJIUzI1NiJ9.fake.signature"))
                .andExpect(status().isUnauthorized());
    }

    /** 登录并把 Token 取出来给别的测试用。 */
    private String loginAndGetToken() throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("""
                                {"username":"tester","password":"123456"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        // 用简单字符串截取取出 token 字段（避免为此引入 JSON 库）
        int start = body.indexOf("\"token\":\"") + "\"token\":\"".length();
        int end = body.indexOf('"', start);
        return body.substring(start, end);
    }
}
