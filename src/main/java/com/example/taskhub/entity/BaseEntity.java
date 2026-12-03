package com.example.taskhub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 实体基类：把「所有表都有的公共字段」抽到这里，子类实体用 {@code @Entity} + 继承即可。
 *
 * <p>在架构中的位置：entity 层最底层，所有业务实体继承它。
 *
 * <p><b>为什么用 @MappedSuperclass 而不是 @Entity：</b>
 * {@code @MappedSuperclass} 表示「这是一段要被继承的映射代码，不是独立的表」，
 * 它的字段会合并进子类的表里，但数据库中不会多出一张 base_entity 表。
 *
 * <p><b>四个公共字段各自解决什么问题：</b>
 * <ul>
 *   <li>{@code id} —— 主键，自增。</li>
 *   <li>{@code createdAt / updatedAt} —— 审计时间，由 {@code @EnableJpaAuditing} 自动填充，
 *       业务代码不用自己 set，也就不会忘记填。</li>
 *   <li>{@code version} —— <b>乐观锁</b>。A 和 B 同时改一条数据时，后提交的那个会拿到
 *       「更新了 0 行」的结果，Hibernate 抛 {@code OptimisticLockingFailureException}，
 *       我们把它翻译成 409 提示前端「数据已被他人修改，请刷新」。</li>
 *   <li>{@code deleted} —— <b>逻辑删除</b>标记。删数据时只把 deleted 置 true 而不是真的 DELETE，
 *       这样数据还能追查、还能恢复。配合实体上的 {@code @SQLRestriction("deleted = false")}
 *       可以让所有查询自动过滤掉已删除数据。</li>
 * </ul>
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class) // 开启审计填充：CreatedDate / LastModifiedDate
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 数据库自增主键
    @Column(name = "id")
    private Long id;

    /** 创建时间：只在第一次 insert 时写入，之后不更新。 */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** 更新时间：每次 update 都会刷新。 */
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** 乐观锁版本号：由 Hibernate 自动维护，业务代码不要手动赋值。 */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    /** 逻辑删除标记：false=正常，true=已删除。 */
    @Column(name = "deleted", nullable = false)
    private Boolean deleted = Boolean.FALSE;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public Boolean getDeleted() {
        return deleted;
    }

    public void setDeleted(Boolean deleted) {
        this.deleted = deleted;
    }
}
