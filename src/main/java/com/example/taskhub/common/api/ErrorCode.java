package com.example.taskhub.common.api;

/**
 * 全局错误码枚举。
 *
 * <p>在架构中的位置：common 层，属于「跨模块通用规范」。Service 抛业务异常时带上这里的错误码，
 * 由 {@code GlobalExceptionHandler} 统一翻译成 HTTP 响应体，前端只需判断 {@code code == 0} 即为成功。
 *
 * <p><b>编码规则（自己定的规范，照着用）：</b>
 * <ul>
 *   <li>{@code 0} —— 成功</li>
 *   <li>{@code 400xx} —— 参数不合法（前端自己传错了，改代码就能修）</li>
 *   <li>{@code 401xx} —— 未认证：没登录、Token 过期、密码错误</li>
 *   <li>{@code 403xx} —— 已认证但没权限</li>
 *   <li>{@code 404xx} —— 资源不存在</li>
 *   <li>{@code 409xx} —— 状态冲突：用户名重复、非法状态流转、并发修改</li>
 *   <li>{@code 500xx} —— 服务端异常（我们的 bug，或第三方服务不可用）</li>
 * </ul>
 */
public enum ErrorCode {

    /** 成功。0 是唯一表示成功的码，其余一律是错误。 */
    SUCCESS(0, "ok"),

    /** 参数校验不通过（@NotBlank / @Size 等校验注解触发）。 */
    PARAM_INVALID(40001, "参数不合法"),

    /** 未登录或登录状态已失效。 */
    UNAUTHORIZED(40100, "未登录或登录已过期，请重新登录"),

    /** 用户名或密码错误。 */
    BAD_CREDENTIALS(40101, "用户名或密码错误"),

    /** Token 无效、被篡改或格式不对。 */
    TOKEN_INVALID(40102, "登录凭证无效"),

    /** 已登录但没有该操作的权限。 */
    FORBIDDEN(40301, "无权访问该资源"),

    /** 用户不存在。 */
    USER_NOT_FOUND(40401, "用户不存在"),

    /** 角色不存在。 */
    ROLE_NOT_FOUND(40402, "角色不存在"),

    /** 任务不存在。 */
    TASK_NOT_FOUND(40403, "任务不存在"),

    /** 用户名已存在。 */
    USERNAME_EXISTS(40901, "用户名已存在"),

    /** 角色编码已存在。 */
    ROLE_CODE_EXISTS(40902, "角色编码已存在"),

    /** 非法的任务状态流转（例如把已完成的任务改回待处理）。 */
    TASK_STATUS_ILLEGAL(40903, "不允许的任务状态流转"),

    /** 乐观锁冲突：这条数据在你编辑期间被别人改过。 */
    TASK_CONCURRENT_MODIFIED(40904, "任务已被他人修改，请刷新后重试"),

    /** 角色下还有用户，不能删。 */
    ROLE_IN_USE(40905, "该角色下仍有用户，无法删除"),

    /** 未配置 GitHub 凭证（缺少环境变量 GITHUB_TOKEN）。 */
    GITHUB_NOT_CONFIGURED(50001, "未配置 GitHub 凭证，请设置环境变量 GITHUB_TOKEN 后重试"),

    /** 调用 GitHub API 失败（网络不通、Token 无效、被限流等）。 */
    GITHUB_REQUEST_FAILED(50002, "调用 GitHub API 失败"),

    /** 服务端内部错误兜底。 */
    INTERNAL_ERROR(50000, "系统内部错误");

    /** 错误码，数字，越大不代表越严重，只代表分类不同。 */
    private final int code;

    /** 默认提示信息，可被调用方覆盖。 */
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
