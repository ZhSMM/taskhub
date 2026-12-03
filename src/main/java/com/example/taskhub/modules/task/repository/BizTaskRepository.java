package com.example.taskhub.modules.task.repository;

import com.example.taskhub.modules.task.entity.BizTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * 任务表的数据访问接口。
 *
 * <p>在架构中的位置：modules/task 模块的数据层。
 */
public interface BizTaskRepository extends JpaRepository<BizTask, Long>, JpaSpecificationExecutor<BizTask> {

    /**
     * 查任务详情时把创建人和处理人一起带出来（join fetch 避免 N+1）。
     *
     * <p>{@code @ManyToOne} 的 join fetch 不会让结果集出现重复行，
     * 所以这里可以安全地和 {@code @RequestParam} 分页一起用。
     */
    @Query("select distinct t from BizTask t "
            + "left join fetch t.assignee a "
            + "left join fetch t.creator c "
            + "where t.id = :id")
    Optional<BizTask> findByIdWithDetails(@Param("id") Long id);

    /** 统计某人负责的任务数（删除用户前的检查、首页统计用）。 */
    long countByAssigneeId(Long assigneeId);
}
