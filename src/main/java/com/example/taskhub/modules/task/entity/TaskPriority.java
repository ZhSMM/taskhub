package com.example.taskhub.modules.task.entity;

/**
 * 任务优先级枚举。
 */
public enum TaskPriority {

    LOW("低"),
    MEDIUM("中"),
    HIGH("高"),
    URGENT("紧急");

    private final String label;

    TaskPriority(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
