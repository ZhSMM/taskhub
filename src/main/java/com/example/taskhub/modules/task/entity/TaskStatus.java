package com.example.taskhub.modules.task.entity;

/**
 * 任务状态枚举。
 *
 * <p>在架构中的位置：modules/task 模块。状态用枚举而不是字符串常量，
 * 好处是编译期就能发现拼写错误，IDE 也能自动补全。
 *
 * <p>数据库里存的是枚举<b>名字</b>（{@code EnumType.STRING}）而不是序号，
 * 这样即使将来往中间插一个新状态，历史数据也不会错位。
 */
public enum TaskStatus {

    /** 待处理：刚创建。 */
    TODO("待处理"),

    /** 进行中：有人在做。 */
    DOING("进行中"),

    /** 待审核：做完了，等人验收。 */
    REVIEW("待审核"),

    /** 已完成：终态。 */
    DONE("已完成"),

    /** 已取消：终态。 */
    CANCELED("已取消");

    private final String label;

    TaskStatus(String label) {
        this.label = label;
    }

    /** 中文名，前端直接展示用。 */
    public String getLabel() {
        return label;
    }
}
