package com.example.taskhub.modules.toolkit.mybatisplus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.taskhub.modules.toolkit.mybatisplus.entity.DemoProduct;
import org.apache.ibatis.annotations.Mapper;

/**
 * 演示用商品 Mapper（MyBatis-Plus 版）。
 *
 * <p>在架构中的位置：modules/toolkit 模块的数据层。
 *
 * <p><b>MyBatis-Plus 的杀手锏：</b>继承 {@link BaseMapper} 后，CRUD 方法全部自动有了：
 * <ul>
 *   <li>{@code insert(entity)} —— 插入</li>
 *   <li>{@code selectById(id)} / {@code selectList(wrapper)} —— 查询</li>
 *   <li>{@code updateById(entity)} —— 更新（带乐观锁）</li>
 *   <li>{@code deleteById(id)} —— 删除（因为有 {@code @TableLogic}，实际执行的是「置 deleted=1」）</li>
 * </ul>
 * 一行 SQL 都不用写。
 */
@Mapper
public interface DemoProductMapper extends BaseMapper<DemoProduct> {
}
