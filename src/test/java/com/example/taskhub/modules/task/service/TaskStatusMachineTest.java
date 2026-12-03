package com.example.taskhub.modules.task.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.task.entity.TaskStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 任务状态机的单元测试。
 *
 * <p>在架构中的位置：src/test/java 下与被测类一一对应。
 *
 * <p><b>这一类测试不需要启动 Spring 容器</b>，直接 {@code new} 一个对象就能测，
 * 跑得飞快，是性价比最高的一类测试。
 */
class TaskStatusMachineTest {

    private final TaskStatusMachine statusMachine = new TaskStatusMachine();

    @Test
    @DisplayName("待处理 可以流转到 进行中")
    void todoCanTransferToDoing() {
        assertThatCode(() -> statusMachine.assertTransferAllowed(TaskStatus.TODO, TaskStatus.DOING))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("进行中 可以流转到 已完成")
    void doingCanTransferToDone() {
        assertThatCode(() -> statusMachine.assertTransferAllowed(TaskStatus.DOING, TaskStatus.DONE))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("已完成 是终态，不能再流转回待处理")
    void doneCannotTransferBack() {
        assertThatThrownBy(() -> statusMachine.assertTransferAllowed(TaskStatus.DONE, TaskStatus.TODO))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TASK_STATUS_ILLEGAL)
                .hasMessageContaining("不允许");
    }

    @Test
    @DisplayName("已取消 是终态")
    void canceledIsFinalState() {
        assertThatThrownBy(() -> statusMachine.assertTransferAllowed(TaskStatus.CANCELED, TaskStatus.DOING))
                .isInstanceOf(BizException.class);
        assertThat(statusMachine.canTransfer(TaskStatus.CANCELED, TaskStatus.DOING)).isFalse();
    }

    @Test
    @DisplayName("流转到相同状态视为重复操作，也会被拒绝")
    void sameStatusIsRejected() {
        assertThatThrownBy(() -> statusMachine.assertTransferAllowed(TaskStatus.TODO, TaskStatus.TODO))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("无需重复流转");
    }
}
