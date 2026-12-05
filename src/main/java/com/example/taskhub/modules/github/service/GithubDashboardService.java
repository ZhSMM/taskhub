package com.example.taskhub.modules.github.service;

import com.example.taskhub.modules.github.config.GithubProperties;
import com.example.taskhub.modules.github.dto.GithubDashboard;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * 仓库看板的聚合服务。
 *
 * <p>在架构中的位置：modules/github 模块的业务层。
 *
 * <p><b>为什么要单独做一个「聚合服务」：</b>
 * 前端想显示一屏数据，需要仓库信息、开放 Issue、开放 PR、最近提交、API 额度五份数据。
 * 如果让前端发 5 个请求，就是 5 次网络往返；后端聚合成一个接口，就是 1 次。
 * 这就是「BFF（Backend for Frontend）」的典型做法。
 *
 * <p><b>代价：</b>这个接口会更慢，而且内部任何一个子调用失败都会拖垮整个接口。
 * 所以这里的每个子调用都限制了条数（只取最近几条），别把整个仓库的数据都拉出来。
 */
@Service
public class GithubDashboardService {

    /** 看板里各类列表最多取多少条。 */
    private static final int ISSUE_LIMIT = 5;
    private static final int PULL_LIMIT = 5;
    private static final int COMMIT_LIMIT = 5;

    private final GithubApiService apiService;
    private final GithubProperties properties;

    public GithubDashboardService(GithubApiService apiService, GithubProperties properties) {
        this.apiService = apiService;
        this.properties = properties;
    }

    /**
     * 汇总一屏仓库数据。
     *
     * @param owner 仓库所有者，null 表示用配置里的默认值
     * @param repo  仓库名，null 表示用配置里的默认值
     */
    public GithubDashboard build(String owner, String repo) {
        String o = hasText(owner) ? owner : properties.getOwner();
        String r = hasText(repo) ? repo : properties.getRepo();

        return new GithubDashboard(
                apiService.getRepository(o, r),
                apiService.listIssues(o, r, "open", 1, ISSUE_LIMIT),
                apiService.listPullRequests(o, r, "open", PULL_LIMIT),
                apiService.listCommits(o, r, COMMIT_LIMIT),
                apiService.getRateLimit(),
                Instant.now());
    }

    /** 贡献者列表（看板里单独一个接口，因为数据量通常比其它大）。 */
    public List<com.example.taskhub.modules.github.dto.GithubContributorView> contributors(String owner, String repo, int size) {
        String o = hasText(owner) ? owner : properties.getOwner();
        String r = hasText(repo) ? repo : properties.getRepo();
        return apiService.listContributors(o, r, size);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
