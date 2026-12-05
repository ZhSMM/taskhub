package com.example.taskhub.modules.toolkit.mybatisplus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.taskhub.modules.toolkit.mybatisplus.entity.DemoProduct;
import com.example.taskhub.modules.toolkit.mybatisplus.mapper.DemoProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

/**
 * 演示用商品服务（MyBatis-Plus 版）。
 *
 * <p>在架构中的位置：modules/toolkit 模块的业务层。
 *
 * <p><b>重点看「条件构造器」：</b>
 * 这里是「传了才加条件，没传就不加」——对应 SQL 里的动态 where。
 * 用 {@code LambdaQueryWrapper} 的好处是<b>写字段名有 IDE 提示</b>，
 * 改字段名编译期就报错，而字符串写 {@code "name"} 不会。
 */
@Service
@Transactional
public class DemoProductService {

    private final DemoProductMapper productMapper;

    public DemoProductService(DemoProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    /**
     * 分页 + 条件查询（条件构造器）。
     *
     * @param keyword  名称模糊搜索，可为空
     * @param category 分类精确匹配，可为空
     */
    @Transactional(readOnly = true)
    public Page<DemoProduct> page(String keyword, String category, int page, int size) {
        LambdaQueryWrapper<DemoProduct> wrapper = Wrappers.<DemoProduct>lambdaQuery()
                // 第一个参数是「条件是否成立」：成立才拼进 SQL
                .like(StringUtils.hasText(keyword), DemoProduct::getName, keyword)
                .eq(StringUtils.hasText(category), DemoProduct::getCategory, category)
                .orderByDesc(DemoProduct::getId);

        // 注意页码：MyBatis-Plus 的 current 从 1 开始，和 Spring Data 的从 0 开始不一样
        return productMapper.selectPage(new Page<>(page, size), wrapper);
    }

    /** 查询单个（逻辑删除的记录查不到，因为 @TableLogic 自动加了 deleted=0）。 */
    @Transactional(readOnly = true)
    public DemoProduct get(Long id) {
        return productMapper.selectById(id);
    }

    /**
     * 新增：created_at / updated_at 由 MetaObjectHandler 自动填，业务代码不用管。
     */
    public DemoProduct create(String name, String category, BigDecimal price, Integer stock) {
        DemoProduct product = new DemoProduct();
        product.setName(name);
        product.setCategory(category);
        product.setPrice(price);
        product.setStock(stock);
        // insert 返回的是「受影响的行数」；自增主键会回填到实体里
        productMapper.insert(product);
        return product;
    }

    /**
     * 更新（带乐观锁）。
     *
     * <p>因为实体上有 {@code @Version}，且注册了乐观锁插件，
     * 生成的 SQL 会带上 {@code WHERE version = ?}。
     * 如果别人先改了这条数据，version 已经变了，这次更新影响 0 行，
     * 返回值就是 0——调用方据此提示「数据已被他人修改」。
     */
    public int update(DemoProduct product) {
        return productMapper.updateById(product);
    }

    /** 删除：因为有 {@code @TableLogic}，实际执行的是 {@code UPDATE ... SET deleted = 1}。 */
    public int delete(Long id) {
        return productMapper.deleteById(id);
    }

    /** 导出用：查全部（不分页）。 */
    @Transactional(readOnly = true)
    public List<DemoProduct> listAll() {
        return productMapper.selectList(Wrappers.<DemoProduct>lambdaQuery()
                .orderByAsc(DemoProduct::getId));
    }
}
