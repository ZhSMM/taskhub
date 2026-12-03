package com.example.taskhub.common.api;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * 统一分页包装。
 *
 * <p>在架构中的位置：common 层。Spring Data 返回的 {@code Page<T>} 是个「很重」的对象
 * （里面含总查询数、是否还有下一页等内部状态），直接丢给前端既啰嗦又容易漏字段。
 * 所以 Service 取到 {@code Page<Entity>} 后，统一转成这个精简的 {@code PageResult<VO>}。
 *
 * @param <T> 列表元素的类型（在本工程里通常是 VO，而不是 Entity）
 */
public record PageResult<T>(
        List<T> list, // 当前页数据
        long total,     // 总记录数
        int page,       // 当前页码，从 1 开始
        int size,       // 每页条数
        int totalPages  // 总页数
) {

    /**
     * 把 Spring Data 的分页对象转换过来。
     *
     * @param page  Spring Data 的分页结果（元素是 Entity）
     * @param mapper Entity → VO 的转换函数
     */
    public static <E, T> PageResult<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResult<>(
                page.getContent().stream().map(mapper).toList(),
                page.getTotalElements(),
                page.getNumber() + 1, // Spring Data 的页码从 0 开始，我们对外统一从 1 开始
                page.getSize(),
                page.getTotalPages());
    }

    /** 空分页结果，用于「查不到任何数据」时省掉判空。 */
    public static <T> PageResult<T> empty(int page, int size) {
        return new PageResult<>(List.of(), 0, page, size, 0);
    }
}
