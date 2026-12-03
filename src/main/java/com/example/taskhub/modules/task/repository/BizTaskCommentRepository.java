package com.example.taskhub.modules.task.repository;

import com.example.taskhub.modules.task.entity.BizTaskComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 任务评论表的数据访问接口。
 *
 * <p>在架构中的位置：modules/task 模块的数据层。
 */
public interface BizTaskCommentRepository extends JpaRepository<BizTaskComment, Long> {

    /** 查某个任务下的所有评论（按时间正序）。 */
    @Query("select c from BizTaskComment c "
            + "left join fetch c.user "
            + "where c.task.id = :taskId order by c.createdAt asc")
    List<BizTaskComment> findByTaskIdWithUser(@Param("taskId") Long taskId);

    /** 统计某个任务的评论数。 */
    long countByTaskId(Long taskId);

    /**
     * 批量统计多个任务的评论数（列表页用，避免 N+1 查询）。
     *
     * <p>返回的每一行是 {@code [taskId, count]} 两个元素组成的数组。
     * 有了它，20 条任务只要 1 次额外查询，而不是 20 次。
     */
    @Query("select c.task.id, count(c) from BizTaskComment c "
            + "where c.task.id in :taskIds group by c.task.id")
    List<Object[]> countGroupByTaskIds(@Param("taskIds") List<Long> taskIds);
}
