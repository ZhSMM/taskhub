package com.example.taskhub.modules.task.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.api.PageResult;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.task.dto.AssignTaskRequest;
import com.example.taskhub.modules.task.dto.ChangeTaskStatusRequest;
import com.example.taskhub.modules.task.dto.CreateTaskRequest;
import com.example.taskhub.modules.task.dto.TaskCommentRequest;
import com.example.taskhub.modules.task.dto.TaskCommentResponse;
import com.example.taskhub.modules.task.dto.TaskResponse;
import com.example.taskhub.modules.task.dto.UpdateTaskRequest;
import com.example.taskhub.modules.task.entity.BizTask;
import com.example.taskhub.modules.task.entity.BizTaskComment;
import com.example.taskhub.modules.task.entity.TaskPriority;
import com.example.taskhub.modules.task.entity.TaskStatus;
import com.example.taskhub.modules.task.repository.BizTaskCommentRepository;
import com.example.taskhub.modules.task.repository.BizTaskRepository;
import com.example.taskhub.modules.user.entity.SysRole;
import com.example.taskhub.modules.user.entity.SysUser;
import com.example.taskhub.modules.user.repository.SysUserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务业务逻辑：整个工程里业务规则最集中的地方。
 *
 * <p>在架构中的位置：modules/task 模块的业务层。
 *
 * <p><b>关于「当前操作人」：</b>Service 方法里没有 HttpServletRequest，
 * 而是由 Controller 把 {@code authentication.getName()}（用户名）传进来。
 * 这样 Service 依然是「纯业务」，将来被定时任务调用时只要传个用户名就行。
 */
@Service
@Transactional
public class TaskService {

    private final BizTaskRepository taskRepository;
    private final BizTaskCommentRepository commentRepository;
    private final SysUserRepository userRepository;
    private final TaskStatusMachine statusMachine;

    public TaskService(BizTaskRepository taskRepository,
                       BizTaskCommentRepository commentRepository,
                       SysUserRepository userRepository,
                       TaskStatusMachine statusMachine) {
        this.taskRepository = taskRepository;
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
        this.statusMachine = statusMachine;
    }

    /** 创建任务：创建人 = 当前登录用户，初始状态固定为 TODO。 */
    public TaskResponse create(CreateTaskRequest request, String operator) {
        SysUser creator = findUserByName(operator);

        BizTask task = new BizTask();
        task.setTitle(request.title());
        task.setContent(request.content());
        task.setStatus(TaskStatus.TODO);
        task.setPriority(request.priority() == null ? TaskPriority.MEDIUM : request.priority());
        task.setCreator(creator);
        task.setDueAt(request.dueAt());
        if (request.assigneeId() != null) {
            task.setAssignee(findUserById(request.assigneeId()));
        }

        return toResponse(taskRepository.save(task), 0L);
    }

    /** 任务详情。 */
    @Transactional(readOnly = true)
    public TaskResponse get(Long id) {
        BizTask task = taskRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new BizException(ErrorCode.TASK_NOT_FOUND));
        return toResponse(task, commentRepository.countByTaskId(id));
    }

    /**
     * 分页 + 多条件查询任务。
     *
     * @param keyword    标题模糊搜索
     * @param status     状态过滤
     * @param priority   优先级过滤
     * @param assigneeId 处理人过滤
     * @param creatorId  创建人过滤
     */
    @Transactional(readOnly = true)
    public PageResult<TaskResponse> page(String keyword,
                                          TaskStatus status,
                                          TaskPriority priority,
                                          Long assigneeId,
                                          Long creatorId,
                                          Pageable pageable) {
        Page<BizTask> page = taskRepository.findAll(buildFilter(keyword, status, priority, assigneeId, creatorId), pageable);

        // 一次查询拿到所有任务的评论数，避免每个任务查一次
        Map<Long, Long> commentCounts = new HashMap<>();
        List<Long> ids = page.getContent().stream().map(BizTask::getId).toList();
        if (!ids.isEmpty()) {
            for (Object[] row : commentRepository.countGroupByTaskIds(ids)) {
                commentCounts.put((Long) row[0], (Long) row[1]);
            }
        }

        return PageResult.of(page, task -> toResponse(task, commentCounts.getOrDefault(task.getId(), 0L)));
    }

    /** 更新任务（只有创建人、处理人或管理员能改）。 */
    public TaskResponse update(Long id, UpdateTaskRequest request, String operator) {
        BizTask task = findTask(id);
        assertCanOperate(task, operator);

        if (StringUtils.hasText(request.title())) {
            task.setTitle(request.title());
        }
        if (request.content() != null) {
            task.setContent(request.content());
        }
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        if (request.dueAt() != null) {
            task.setDueAt(request.dueAt());
        }
        return toResponse(taskRepository.save(task), commentRepository.countByTaskId(id));
    }

    /**
     * 变更任务状态。
     *
     * <p>两步校验：<b>①</b> 状态机允许不允许流转；<b>②</b> 当前用户有没有权限操作这条任务。
     */
    public TaskResponse changeStatus(Long id, ChangeTaskStatusRequest request, String operator) {
        BizTask task = findTask(id);
        assertCanOperate(task, operator);

        statusMachine.assertTransferAllowed(task.getStatus(), request.status());
        task.setStatus(request.status());
        // 流转到「已完成」时自动记完成时间
        if (request.status() == TaskStatus.DONE) {
            task.setFinishedAt(LocalDateTime.now());
        }
        return toResponse(taskRepository.save(task), commentRepository.countByTaskId(id));
    }

    /** 指派 / 转派处理人。 */
    public TaskResponse assign(Long id, AssignTaskRequest request, String operator) {
        BizTask task = findTask(id);
        assertCanOperate(task, operator);

        task.setAssignee(findUserById(request.assigneeId()));
        return toResponse(taskRepository.save(task), commentRepository.countByTaskId(id));
    }

    /** 删除任务（逻辑删除，只有创建人或管理员能删）。 */
    public void delete(Long id, String operator) {
        BizTask task = findTask(id);
        SysUser current = findUserByName(operator);
        if (!isAdmin(current) && !isSameUser(task.getCreator(), current)) {
            throw new BizException(ErrorCode.FORBIDDEN, "只有创建人或管理员可以删除任务");
        }
        task.setDeleted(Boolean.TRUE);
        taskRepository.save(task);
    }

    /** 给任务加评论。 */
    public TaskCommentResponse addComment(Long taskId, TaskCommentRequest request, String operator) {
        BizTask task = findTask(taskId);
        SysUser user = findUserByName(operator);

        BizTaskComment comment = new BizTaskComment();
        comment.setTask(task);
        comment.setUser(user);
        comment.setContent(request.content());
        BizTaskComment saved = commentRepository.save(comment);

        return toCommentResponse(saved);
    }

    /** 任务下的评论列表。 */
    @Transactional(readOnly = true)
    public List<TaskCommentResponse> listComments(Long taskId) {
        findTask(taskId); // 校验任务存在，不存在直接 404
        return commentRepository.findByTaskIdWithUser(taskId).stream()
                .map(this::toCommentResponse)
                .toList();
    }

    // ------------------------------------------------------------------
    // 内部私有方法
    // ------------------------------------------------------------------

    /**
     * 业务级权限校验：创建人、处理人、管理员三者之一才能操作。
     *
     * <p><b>为什么权限校验要写在 Service 而不是只写 Controller：</b>
     * URL 级权限只能拦住「没登录的人」和「角色不对的人」，
     * 但「普通用户想改别人的任务」这种「行级权限」必须结合业务数据判断，
     * 只有 Service 才有数据。
     */
    private void assertCanOperate(BizTask task, String operator) {
        SysUser current = findUserByName(operator);
        if (isAdmin(current)) {
            return;
        }
        if (isSameUser(task.getCreator(), current) || isSameUser(task.getAssignee(), current)) {
            return;
        }
        throw new BizException(ErrorCode.FORBIDDEN, "只有创建人、处理人或管理员可以操作该任务");
    }

    /** 判断两个用户是不是同一个人（注意 creator/assignee 可能是懒加载代理，要比 id）。 */
    private boolean isSameUser(SysUser a, SysUser b) {
        return a != null && b != null && a.getId() != null && a.getId().equals(b.getId());
    }

    /** 判断是不是管理员。 */
    private boolean isAdmin(SysUser user) {
        return user.getRoles().stream().map(SysRole::getCode).anyMatch("ADMIN"::equals);
    }

    private BizTask findTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new BizException(ErrorCode.TASK_NOT_FOUND));
    }

    private SysUser findUserByName(String username) {
        return userRepository.findByUsernameWithRoles(username)
                .orElseThrow(() -> new BizException(ErrorCode.USER_NOT_FOUND));
    }

    private SysUser findUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BizException(ErrorCode.USER_NOT_FOUND));
    }

    /** 组装动态查询条件。 */
    private Specification<BizTask> buildFilter(String keyword,
                                               TaskStatus status,
                                               TaskPriority priority,
                                               Long assigneeId,
                                               Long creatorId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                predicates.add(cb.like(cb.lower(root.get("title")),
                        "%" + keyword.toLowerCase() + "%"));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (assigneeId != null) {
                predicates.add(cb.equal(root.get("assignee").get("id"), assigneeId));
            }
            if (creatorId != null) {
                predicates.add(cb.equal(root.get("creator").get("id"), creatorId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /** Entity → VO。 */
    private TaskResponse toResponse(BizTask task, long commentCount) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getContent(),
                task.getStatus(),
                task.getStatus().getLabel(),
                task.getPriority(),
                task.getPriority().getLabel(),
                task.getCreator() == null ? null : task.getCreator().getId(),
                task.getCreator() == null ? null : task.getCreator().getNickname(),
                task.getAssignee() == null ? null : task.getAssignee().getId(),
                task.getAssignee() == null ? null : task.getAssignee().getNickname(),
                task.getDueAt(),
                task.getFinishedAt(),
                commentCount,
                task.getCreatedAt(),
                task.getUpdatedAt());
    }

    private TaskCommentResponse toCommentResponse(BizTaskComment comment) {
        return new TaskCommentResponse(
                comment.getId(),
                comment.getTask() == null ? null : comment.getTask().getId(),
                comment.getUser() == null ? null : comment.getUser().getId(),
                comment.getUser() == null ? null : comment.getUser().getNickname(),
                comment.getContent(),
                comment.getCreatedAt());
    }
}
