package com.example.taskhub.modules.audit.repository;

import com.example.taskhub.modules.audit.entity.SysAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * 操作日志表的数据访问接口。
 *
 * <p>在架构中的位置：modules/audit 模块的数据层。
 */
public interface SysAuditLogRepository extends JpaRepository<SysAuditLog, Long>, JpaSpecificationExecutor<SysAuditLog> {
}
