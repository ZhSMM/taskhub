package com.example.taskhub.modules.github.dto;

import java.time.Instant;

/**
 * GitHub 提交记录（对应 {@code GET /repos/{owner}/{repo}/commits}）。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * <p><b>注意有两个 author：</b>
 * <ul>
 *   <li>{@code author} —— GitHub 平台上的账号，匿名提交时可能为 null；</li>
 *   <li>{@code commit.author} —— 这次提交里写的 Git 作者名和邮箱，
 *       它来自 git 提交本身，<b>不一定是 GitHub 账号</b>。</li>
 * </ul>
 * 两个都要留着，才能在「谁提交的」这个问题上不出错。
 *
 * @param sha       提交 SHA
 * @param htmlUrl   网页地址
 * @param author    GitHub 账号（可能为 null）
 * @param commit    提交详情
 */
public record GithubCommitView(
        String sha,
        String htmlUrl,
        GithubUserView author,
        CommitDetail commit) {

    /**
     * 提交详情。
     *
     * @param message 提交信息
     * @param author  git 提交里的作者信息
     */
    public record CommitDetail(String message, CommitAuthor author) {
    }

    /**
     * git 提交作者。
     *
     * @param name  名字
     * @param email 邮箱
     * @param date  提交时间
     */
    public record CommitAuthor(String name, String email, Instant date) {
    }
}
