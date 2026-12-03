package com.example.taskhub.common.api;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * 分页参数：把前端传来的 page/size 变成 Spring Data 的 {@link Pageable}。
 *
 * <p>在架构中的位置：common 层。
 *
 * <p><b>为什么要单独封装：</b>
 * <ul>
 *   <li>前端习惯从第 1 页开始数，Spring Data 从第 0 页开始，要做转换；</li>
 *   <li>必须限制 size 上限，否则前端传 {@code size=100000} 会把数据库拖垮。</li>
 * </ul>
 */
public record PageQuery(int page, int size) {

    /** 每页最大条数。 */
    public static final int MAX_SIZE = 100;

    /** 每页默认条数。 */
    public static final int DEFAULT_SIZE = 10;

    /**
     * 构造分页参数，自动做「非法值兜底」。
     *
     * @param page 前端页码，从 1 开始；null 或小于 1 时按 1 处理
     * @param size 每页条数；null 或小于 1 时用默认值，超过上限时截断
     */
    public static PageQuery of(Integer page, Integer size) {
        int safePage = (page == null || page < 1) ? 1 : page;
        int safeSize = (size == null || size < 1) ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        return new PageQuery(safePage, safeSize);
    }

    /** 转成 Spring Data 的 Pageable（注意页码要减 1）。 */
    public Pageable toPageable() {
        return PageRequest.of(page - 1, size);
    }
}
