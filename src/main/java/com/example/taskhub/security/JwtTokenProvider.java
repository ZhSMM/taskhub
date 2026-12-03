package com.example.taskhub.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

/**
 * JWT 签发与解析工具。
 *
 * <p>在架构中的位置：security 层，是「登录」和「鉴权」两件事的公共基础。
 *
 * <p><b>JWT 是什么：</b>三段用 {@code .} 连接的 Base64 字符串：{@code header.payload.signature}。
 * <ul>
 *   <li>header：用什么算法签名（HS256）</li>
 *   <li>payload：业务数据（用户 ID、角色、过期时间）—— <b>只是编码，不是加密</b>，
 *       所以绝对不能把密码之类的敏感信息放进去</li>
 *   <li>signature：用密钥对前两段做的签名，服务端用同一把密钥验签就知道 Token 有没有被篡改</li>
 * </ul>
 * 好处是服务端不用存会话（无状态），任何一台机器都能校验同一个 Token。
 *
 * <p><b>JJWT 0.12 API 注意：</b>解析时要显式提供验签用的密钥：
 * {@code Jwts.parser().verifyWith(key).build().parseSignedClaims(token)}。
 */
@Component
public class JwtTokenProvider {

    /** 签发/验签用的密钥。HS256 要求密钥至少 256 位（32 字节），否则启动就报错。 */
    private final SecretKey secretKey;

    /** Token 有效期（秒）。 */
    private final long expireSeconds;

    /** 签发者标识，写进 payload，方便以后区分不同系统的 Token。 */
    private final String issuer;

    public JwtTokenProvider(@Value("${jwt.secret}") String secret,
                            @Value("${jwt.expire-seconds}") long expireSeconds,
                            @Value("${jwt.issuer}") String issuer) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireSeconds = expireSeconds;
        this.issuer = issuer;
    }

    /**
     * 为某个用户签发 Token。
     *
     * @param userDetails 用户信息（用户名 + 角色）
     * @return 形如 {@code eyJhbGci...} 的 Token 字符串
     */
    public String generateToken(UserDetails userDetails, List<String> roles) {
        Instant now = Instant.now();
        Instant expiry = now.plus(expireSeconds, ChronoUnit.SECONDS);
        return Jwts.builder()
                .subject(userDetails.getUsername())   // 标准字段：谁
                .issuer(issuer)                        // 标准字段：谁签的
                .claim("roles", roles)                 // 自定义字段：角色列表
                .issuedAt(Date.from(now))              // 标准字段：签发时间
                .expiration(Date.from(expiry))         // 标准字段：过期时间
                .signWith(secretKey)                   // 用 HS256 签名
                .compact();
    }

    /**
     * 解析 Token 取出用户名。Token 非法或过期时抛 {@code JwtException}。
     */
    public String getUsername(String token) {
        return parseClaims(token).getSubject();
    }

    /** 取出 Token 里的角色列表。 */
    @SuppressWarnings("unchecked")
    public List<String> getRoles(String token) {
        Object roles = parseClaims(token).get("roles");
        return roles instanceof List<?> list ? (List<String>) list : List.of();
    }

    /** 取过期时间（毫秒时间戳）。 */
    public long getExpiresAtMillis(String token) {
        return parseClaims(token).getExpiration().getTime();
    }

    /**
     * 校验 Token 是否有效（签名对、没过期）。
     *
     * @return true=有效；false=无效或过期
     */
    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** 统一解析入口：验签 + 解析 payload。 */
    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)          // 告诉它用哪把钥匙验签
                .requireIssuer(issuer)          // 顺带校验签发者
                .build()
                .parseSignedClaims(token)       // 解析并验签
                .getPayload();
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }
}
