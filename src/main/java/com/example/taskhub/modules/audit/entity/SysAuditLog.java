package com.example.taskhub.modules.audit.entity;

import com.example.taskhub.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;

/**
 * 操作日志实体，对应数据库表 {@code sys_audit_log}。
 *
 * <p>在架构中的位置：modules/audit 模块的数据层。
 *
 * <p>审计日志只写不改，所以实体上不提供 update 相关操作。
 */
@Entity
@Table(name = "sys_audit_log")
@SQLRestriction("deleted = false")
public class SysAuditLog extends BaseEntity {

    /** 操作人 ID。 */
    @Column(name = "user_id")
    private Long userId;

    /** 操作人用户名（冗余存一份：即使用户被删了，日志仍可读）。 */
    @Column(name = "username", length = 50)
    private String username;

    /** 所属模块。 */
    @Column(name = "module", length = 50)
    private String module;

    /** 操作说明。 */
    @Column(name = "operation", length = 100)
    private String operation;

    /** HTTP 方法。 */
    @Column(name = "method", length = 10)
    private String method;

    /** 请求地址。 */
    @Column(name = "uri", length = 255)
    private String uri;

    /** 请求参数（JSON 字符串）。 */
    @Column(name = "params", length = 2000)
    private String params;

    /** 来源 IP。 */
    @Column(name = "ip", length = 64)
    private String ip;

    /** 结果：SUCCESS / FAIL。 */
    @Column(name = "result", length = 20)
    private String result;

    /** 耗时（毫秒）。 */
    @Column(name = "duration_ms")
    private Long durationMs;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getUri() {
        return uri;
    }

    public void setUri(String uri) {
        this.uri = uri;
    }

    public String getParams() {
        return params;
    }

    public void setParams(String params) {
        this.params = params;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }
}
