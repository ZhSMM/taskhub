package com.example.taskhub.modules.github.dto;

/**
 * GitHub Issue / PR 标签。
 *
 * <p>在架构中的位置：modules/github 模块的 DTO 层。
 *
 * @param name        标签名
 * @param color       颜色（十六进制，不带 #）
 * @param description 标签说明
 */
public record GithubLabelView(String name, String color, String description) {
}
