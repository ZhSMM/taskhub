package com.example.taskhub.modules.task.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.task.entity.TaskStatus;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 任务状态机：定义「哪些状态之间可以流转」。
 *
 * <p>在架构中的位置：modules/task 模块的业务规则组件。
 *
 * <p><b>为什么要单独做成状态机：</b>
 * 如果把流转规则写成 {@code if (status == TODO && newStatus == DOING) ...} 散落在 Service 里，
 * 规则会越写越乱，而且没法一眼看出「哪些状态是死胡同」。
 * 用一张表把规则集中声明出来，改规则只改这一处。
 *
 * <pre>
 *   TODO ──→ DOING ──→ REVIEW ──→ DONE
 *    │         │          │
 *    └─────────┴──────────┴──→ CANCELED
 * </pre>
 */
@Component
public class TaskStatusMachine {

    /** 每个状态允许流转到的下一批状态。 */
    private static final Map<TaskStatus, Set<TaskStatus>> ALLOWED_TRANSITIONS = Map.of(
            TaskStatus.TODO, EnumSet.of(TaskStatus.DOING, TaskStatus.CANCELED),
            TaskStatus.DOING, EnumSet.of(TaskStatus.REVIEW, TaskStatus.DONE, TaskStatus.CANCELED),
            TaskStatus.REVIEW, EnumSet.of(TaskStatus.DOING, TaskStatus.DONE, TaskStatus.CANCELED),
            // DONE 和 CANCELED 是终态，不能再流转
            TaskStatus.DONE, EnumSet.noneOf(TaskStatus.class),
            TaskStatus.CANCELED, EnumSet.noneOf(TaskStatus.class));

    /**
     * 校验状态流转是否合法，非法就抛业务异常（409）。
     *
     * @param from 当前状态
     * @param to   目标状态
     */
    public void assertTransferAllowed(TaskStatus from, TaskStatus to) {
        if (from == to) {
            throw new BizException(ErrorCode.TASK_STATUS_ILLEGAL,
                    "任务已经处于「" + from.getLabel() + "」状态，无需重复流转");
        }
        Set<TaskStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(from, Set.of());
        if (!allowed.contains(to)) {
            throw new BizException(ErrorCode.TASK_STATUS_ILLEGAL,
                    "不允许从「" + from.getLabel() + "」流转到「" + to.getLabel() + "」");
        }
    }

    /** 目标状态是否可以流转（供前端做按钮置灰）。 */
    public boolean canTransfer(TaskStatus from, TaskStatus to) {
        return ALLOWED_TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }
}
