package com.example.taskhub.modules.github.repository;

import com.example.taskhub.modules.github.entity.GithubIssueLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 任务↔Issue 关联关系的数据访问接口。
 *
 * <p>在架构中的位置：modules/github 模块的数据层。
 *
 * <p><b>Spring Data 的魔法：</b>只要接口继承 {@code JpaRepository}，
 * 就能白拿 {@code save / findById / findAll / deleteById…} 一整套方法，
 * 方法名以 {@code findBy} 开头时，Spring Data 会按「字段名 + 条件关键字」自动推导 SQL。
 * 这里显式写 {@code @Query} 的两条，是因为需要带上 JOIN 或排序，
 * 名字推导表达不了。
 */
public interface GithubIssueLinkRepository extends JpaRepository<GithubIssueLink, Long> {

    /** 按任务查关联关系（一个任务最多一条）。 */
    Optional<GithubIssueLink> findByTaskId(Long taskId);

    /** 按「仓库 + Issue 编号」查关联关系（远端来的事件用它反查本地任务）。 */
    Optional<GithubIssueLink> findByRepoFullNameAndIssueNumber(String repoFullName, Long issueNumber);

    /** 全部关联关系，按任务 ID 排序。 */
    List<GithubIssueLink> findAllByOrderByTaskIdAsc();

    /**
     * 取出所有关联关系，并把任务一并查出来（避免 N+1 次查询）。
     *
     * <p>{@code join fetch} 是 JPA 的「关联抓取」：一条 SQL 里把关联表也查出来，
     * 后面访问 {@code link.getTask().getTitle()} 不会再发第二条 SQL。
     */
    @Query("select l from GithubIssueLink l join fetch l.task order by l.task.id asc")
    List<GithubIssueLink> findAllWithTask();

    /** 统计某个任务是否已经关联过远端 Issue。 */
    boolean existsByTaskId(Long taskId);

    /** 按任务 ID 查（@Query 版本，返回多条时用第一个）。 */
    @Query("select l from GithubIssueLink l where l.task.id = :taskId")
    List<GithubIssueLink> findLinksByTaskId(@Param("taskId") Long taskId);
}
