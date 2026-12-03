package com.example.taskhub.modules.audit.controller;

import com.example.taskhub.common.api.PageQuery;
import com.example.taskhub.common.api.PageResult;
import com.example.taskhub.common.api.Result;
import com.example.taskhub.modules.audit.entity.SysAuditLog;
import com.example.taskhub.modules.audit.service.AuditLogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志查询接口。
 *
 * <p>在架构中的位置：modules/audit 模块的接口层。
 */
@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    /** 分页查询操作日志（仅管理员可看）。 */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<SysAuditLog>> page(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String result,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        PageQuery query = PageQuery.of(page, size);
        return Result.ok(auditLogService.page(username, module, result, query.toPageable()));
    }
}
