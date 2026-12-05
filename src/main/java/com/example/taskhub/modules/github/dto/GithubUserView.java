package com.example.taskhub.modules.github.dto;

/**
 * GitHub 用户（仓库作者、Issue 提交人…）的只读视图。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * <p><b>为什么用 record：</b>GitHub 返回的数据我们只读不改，record 天然不可变，
 * 且字段名直接对应 JSON 里的键（经过 snake_case 映射）。
 *
 * @param login     GitHub 用户名（唯一标识）
 * @param id        GitHub 内部数字 ID
 * @param avatarUrl 头像地址
 * @param htmlUrl   个人主页
 * @param type      账号类型：User / Organization / Bot
 */
public record GithubUserView(
        String login,
        Long id,
        String avatarUrl,
        String htmlUrl,
        String type) {
}
