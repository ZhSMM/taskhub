package com.example.taskhub.modules.toolkit.mybatisplus.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 演示用商品实体（MyBatis-Plus 版）。
 *
 * <p>在架构中的位置：modules/toolkit 模块的数据层。
 *
 * <p><b>对照 {@code SysUser}（JPA 版）看差异：</b>
 * <table border="1">
 *   <tr><th></th><th>JPA（{@code @Entity}）</th><th>MyBatis-Plus（{@code @TableName}）</th></tr>
 *   <tr><td>表名</td><td>{@code @Table(name=...)}</td><td>{@code @TableName("...")}</td></tr>
 *   <tr><td>主键</td><td>{@code @Id @GeneratedValue}</td><td>{@code @TableId(type=AUTO)}</td></tr>
 *   <tr><td>列名</td><td>{@code @Column(name=...)}</td><td>默认驼峰转下划线，必要时用 {@code @TableField}</td></tr>
 *   <tr><td>逻辑删除</td><td>{@code @SQLRestriction}</td><td>{@code @TableLogic}（自动拼 where deleted=0）</td></tr>
 *   <tr><td>乐观锁</td><td>{@code @Version}</td><td>{@code @Version} + 乐观锁插件</td></tr>
 *   <tr><td>自动填充</td><td>{@code @CreatedDate} + 审计</td><td>{@code @TableField(fill=...)} + MetaObjectHandler</td></tr>
 * </table>
 */
@TableName("demo_product")
public class DemoProduct {

    @TableId(type = IdType.AUTO) // 主键，自增
    private Long id;

    private String name;

    private String category;

    private BigDecimal price;

    private Integer stock;

    /** 创建时间：insert 时由 MetaObjectHandler 自动填。 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间：insert 和 update 时都自动填。 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 乐观锁版本号：需要注册 OptimisticLockerInnerInterceptor 才生效。 */
    @Version
    private Integer version;

    /** 逻辑删除标记：0=正常，1=已删除。查询自动过滤，更新自动变成「置 1」。 */
    @TableLogic
    private Integer deleted;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
