package com.example.taskhub.modules.task.controller;

import com.example.taskhub.common.api.PageQuery;
import com.example.taskhub.common.api.PageResult;
import com.example.taskhub.common.api.Result;
import com.example.taskhub.modules.audit.annotation.OperationLog;
import com.example.taskhub.modules.task.dto.AssignTaskRequest;
import com.example.taskhub.modules.task.dto.ChangeTaskStatusRequest;
import com.example.taskhub.modules.task.dto.CreateTaskRequest;
import com.example.taskhub.modules.task.dto.TaskCommentRequest;
import com.example.taskhub.modules.task.dto.TaskCommentResponse;
import com.example.taskhub.modules.task.dto.TaskResponse;
import com.example.taskhub.modules.task.dto.UpdateTaskRequest;
import com.example.taskhub.modules.task.entity.TaskPriority;
import com.example.taskhub.modules.task.entity.TaskStatus;
import com.example.taskhub.modules.task.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 任务管理接口。
 *
 * <p>在架构中的位置：modules/task 模块的接口层。
 *
 * <p><b>RESTful 的一点实践：</b>
 * <ul>
 *   <li>{@code PUT /tasks/{id}} —— 整体更新资源</li>
 *   <li>{@code PATCH /tasks/{id}/status} —— 局部更新（只改状态）</li>
 * </ul>
 * 用 PATCH 而不是 POST，是因为语义更准确：PATCH 表示「部分修改」。
 */
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    /** 创建任务。 */
    @PostMapping
    @OperationLog(module = "任务", operation = "创建任务")
    public Result<TaskResponse> create(@Valid @RequestBody CreateTaskRequest request,
                                       Authentication authentication) {
        return Result.ok(taskService.create(request, authentication.getName()));
    }

    /** 分页查询任务，支持状态/优先级/处理人/创建人/关键字过滤。 */
    @GetMapping
    public Result<PageResult<TaskResponse>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) Long creatorId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        PageQuery query = PageQuery.of(page, size);
        return Result.ok(taskService.page(keyword, status, priority, assigneeId, creatorId, query.toPageable()));
    }

    /** 任务详情。 */
    @GetMapping("/{id}")
    public Result<TaskResponse> get(@PathVariable Long id) {
        return Result.ok(taskService.get(id));
    }

    /** 更新任务基本信息。 */
    @PutMapping("/{id}")
    @OperationLog(module = "任务", operation = "更新任务")
    public Result<TaskResponse> update(@PathVariable Long id,
                                       @Valid @RequestBody UpdateTaskRequest request,
                                       Authentication authentication) {
        return Result.ok(taskService.update(id, request, authentication.getName()));
    }

    /** 变更任务状态（状态机校验 + 权限校验）。 */
    @PatchMapping("/{id}/status")
    @OperationLog(module = "任务", operation = "变更任务状态")
    public Result<TaskResponse> changeStatus(@PathVariable Long id,
                                             @Valid @RequestBody ChangeTaskStatusRequest request,
                                             Authentication authentication) {
        return Result.ok(taskService.changeStatus(id, request, authentication.getName()));
    }

    /** 指派 / 转派处理人。 */
    @PutMapping("/{id}/assignee")
    public Result<TaskResponse> assign(@PathVariable Long id,
                                       @Valid @RequestBody AssignTaskRequest request,
                                       Authentication authentication) {
        return Result.ok(taskService.assign(id, request, authentication.getName()));
    }

    /** 删除任务（逻辑删除）。 */
    @DeleteMapping("/{id}")
    @OperationLog(module = "任务", operation = "删除任务")
    public Result<Void> delete(@PathVariable Long id, Authentication authentication) {
        taskService.delete(id, authentication.getName());
        return Result.ok();
    }

    /** 给任务加评论。 */
    @PostMapping("/{id}/comments")
    public Result<TaskCommentResponse> addComment(@PathVariable Long id,
                                                  @Valid @RequestBody TaskCommentRequest request,
                                                  Authentication authentication) {
        return Result.ok(taskService.addComment(id, request, authentication.getName()));
    }

    /** 查看任务下的评论。 */
    @GetMapping("/{id}/comments")
    public Result<List<TaskCommentResponse>> listComments(@PathVariable Long id) {
        return Result.ok(taskService.listComments(id));
    }
}
