package com.example.taskhub.modules.task.controller;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.api.PageResult;
import com.example.taskhub.common.api.Result;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.task.dto.TaskResponse;
import com.example.taskhub.modules.task.entity.TaskPriority;
import com.example.taskhub.modules.task.entity.TaskStatus;
import com.example.taskhub.modules.task.service.TaskService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 任务 Controller 的切片测试。
 *
 * <p><b>什么是「切片测试」：</b>
 * {@code @WebMvcTest} 只会加载 Web 层相关的 Bean（Controller、异常处理器、Jackson 配置），
 * Service 用 {@code @MockitoBean} 换成假的。这样测得快，又不用准备数据库。
 *
 * <p><b>Boot 4 的两个变化（照着老教程写会编译失败）：</b>
 * <ol>
 *   <li>{@code @WebMvcTest} 的包名变成了 {@code org.springframework.boot.webmvc.test.autoconfigure}；</li>
 *   <li>{@code @MockBean} 已被移除，改用 {@code @MockitoBean}
 *       （{@code org.springframework.test.context.bean.override.mockito}）。</li>
 * </ol>
 */
@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false) // 关掉安全过滤器链：本类只测 Controller 逻辑，鉴权由集成测试负责
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    /**
     * 为什么这里还要 mock 一个 JWT 组件？
     *
     * <p>{@code @WebMvcTest} 切片除了 Controller，还会加载应用里的 {@code Filter} Bean
     * （{@code JwtAuthenticationFilter} 就是一个 Filter），但它依赖的
     * {@code JwtTokenProvider} 是普通组件，不在切片范围内 → 容器启动时报
     * "No qualifying bean of type JwtTokenProvider"。
     *
     * <p>解决办法就是用 {@code @MockitoBean} 把这个依赖补上，
     * 这就是「切片刻意裁剪组件，缺失的依赖要手动补」这个坑的典型例子。
     */
    @MockitoBean
    private com.example.taskhub.security.JwtTokenProvider jwtTokenProvider;

    /**
     * 手工往 MDC 里放一个 traceId。
     *
     * <p>真实环境里这个值由 {@code TraceIdFilter} 写入，但本测试用
     * {@code addFilters = false} 关掉了过滤器链，所以要自己模拟。
     * MDC 就是「给当前线程贴的日志便签」，{@code Result} 里的 traceId 正是从它读出来的。
     */
    @BeforeEach
    void setUpTraceId() {
        MDC.put("traceId", "test-trace-id");
    }

    @AfterEach
    void clearTraceId() {
        MDC.remove("traceId");
    }

    @Test
    @DisplayName("创建任务：标题为空时返回 400 和可读的字段错误信息")
    void createTaskValidationFails() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"","content":"缺少标题"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.PARAM_INVALID.getCode()))
                .andExpect(jsonPath("$.message").value("任务标题不能为空"));
    }

    @Test
    @DisplayName("创建任务：请求体不是合法 JSON 时返回 400")
    void createTaskWithBrokenJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.PARAM_INVALID.getCode()));
    }

    @Test
    @DisplayName("查询任务：任务不存在时返回 404 和业务错误码")
    void getTaskNotFound() throws Exception {
        given(taskService.get(anyLong()))
                .willThrow(new BizException(ErrorCode.TASK_NOT_FOUND));

        mockMvc.perform(get("/api/tasks/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.TASK_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.message").value("任务不存在"))
                .andExpect(jsonPath("$.traceId").value("test-trace-id"));
    }

    @Test
    @DisplayName("分页查询任务：返回统一分页结构")
    void pageTasksReturnsPageResult() throws Exception {
        TaskResponse task = new TaskResponse(
                1L, "写文档", null, TaskStatus.TODO, "待处理",
                TaskPriority.HIGH, "高", 1L, "admin", null, null,
                null, null, 0L, null, null);
        // 注意：keyword 等筛选参数没传时是 null，所以要用 any()（能匹配 null），
      // 不能用 anyString()（只匹配非 null 的字符串），否则 mock 不命中、返回 null。
        given(taskService.page(any(), any(), any(), any(), any(), any()))
                .willReturn(new PageResult<>(List.of(task), 1, 1, 10, 1));

        mockMvc.perform(get("/api/tasks").param("page", "1").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].title").value("写文档"))
                .andExpect(jsonPath("$.data.list[0].statusLabel").value("待处理"));
    }
}
