package com.example.taskhub.modules.audit.service;

import com.example.taskhub.common.api.PageResult;
import com.example.taskhub.modules.audit.entity.SysAuditLog;
import com.example.taskhub.modules.audit.repository.SysAuditLogRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志业务逻辑。
 *
 * <p>在架构中的位置：modules/audit 模块的业务层。
 */
@Service
@Transactional
public class AuditLogService {

    private final SysAuditLogRepository auditLogRepository;

    public AuditLogService(SysAuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * 保存一条操作日志。
     *
     * <p><b>{@code Propagation.REQUIRES_NEW} 是什么意思：</b>
     * 「无论外层有没有事务，都新开一个事务」。
     * 用在这里的原因是：业务操作失败时，外层事务会回滚，
     * 如果日志跟着回滚，就恰好丢失了「失败操作」的记录 —— 而失败的操作恰恰最需要被记录。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void save(SysAuditLog log) {
        auditLogRepository.save(log);
    }

    /** 分页查询操作日志。 */
    @Transactional(readOnly = true)
    public PageResult<SysAuditLog> page(String username, String module, String result, Pageable pageable) {
        Page<SysAuditLog> page = auditLogRepository.findAll(buildFilter(username, module, result), pageable);
        return PageResult.of(page, item -> item);
    }

    private Specification<SysAuditLog> buildFilter(String username, String module, String result) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(username)) {
                predicates.add(cb.like(cb.lower(root.get("username")), "%" + username.toLowerCase() + "%"));
            }
            if (StringUtils.hasText(module)) {
                predicates.add(cb.equal(root.get("module"), module));
            }
            if (StringUtils.hasText(result)) {
                predicates.add(cb.equal(root.get("result"), result));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
