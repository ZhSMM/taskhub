package com.example.taskhub.modules.github.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.github.config.GithubProperties;
import com.example.taskhub.modules.github.dto.GithubIssueLinkView;
import com.example.taskhub.modules.github.dto.GithubIssueView;
import com.example.taskhub.modules.github.dto.GithubSyncDiffItem;
import com.example.taskhub.modules.github.dto.GithubSyncResult;
import com.example.taskhub.modules.github.entity.GithubIssueLink;
import com.example.taskhub.modules.github.entity.GithubSyncState;
import com.example.taskhub.modules.github.repository.GithubIssueLinkRepository;
import com.example.taskhub.modules.task.entity.BizTask;
import com.example.taskhub.modules.task.entity.TaskStatus;
import com.example.taskhub.modules.task.repository.BizTaskRepository;
import com.example.taskhub.modules.task.service.TaskStatusMachine;
import com.example.taskhub.modules.user.entity.SysUser;
import com.example.taskhub.modules.user.repository.SysUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 「本地任务 ↔ GitHub Issue」双向同步的业务逻辑。
 *
 * <p>在架构中的位置：modules/github 模块的业务层，是本模块最核心的服务。
 *
 * <p><b>同步的三个方向：</b>
 * <ul>
 *   <li><b>PUSH（本地 → 远端）</b>：把 TaskHub 的任务推成 GitHub Issue；
 *       已经推过就更新 Issue 的标题、正文和开关状态。</li>
 *   <li><b>PULL（远端 → 本地）</b>：把 GitHub 上的 Issue 拉成 TaskHub 任务；
 *       已经拉过就更新本地任务的内容和状态。</li>
 *   <li><b>DIFF（比对）</b>：只看不改，列出「谁比谁新」，让人决定要不要同步。</li>
 * </ul>
 *
 * <p><b>状态映射（GitHub 只有 open/closed 两态，任务有五态）：</b>
 * <pre>
 *   任务 DONE / CANCELED  →  Issue closed
 *   任务 TODO / DOING / REVIEW → Issue open
 *
 *   Issue closed → 任务 DONE
 *   Issue open   → 保持任务当前状态（不因为 Issue 被 reopen 就把 DONE 改回去）
 * </pre>
 * 遇到状态机不允许的流转（比如 TODO 直接变 DONE），<b>跳过并在结果里说明</b>，
 * 而不是抛异常中断整批同步——部分成功比全盘失败更有用。
 */
@Service
public class GithubIssueSyncService {

    private static final Logger log = LoggerFactory.getLogger(GithubIssueSyncService.class);

    /** 写在 Issue 正文里的标记，用来识别「这个 Issue 是 TaskHub 推上去的」。 */
    private static final String TASKHUB_MARKER_PREFIX = "<!-- taskhub:task=";
    private static final String TASKHUB_MARKER_SUFFIX = " -->";

    private final GithubApiService apiService;
    private final GithubIssueLinkRepository linkRepository;
    private final BizTaskRepository taskRepository;
    private final SysUserRepository userRepository;
    private final TaskStatusMachine statusMachine;
    private final GithubProperties properties;

    public GithubIssueSyncService(GithubApiService apiService,
                                  GithubIssueLinkRepository linkRepository,
                                  BizTaskRepository taskRepository,
                                  SysUserRepository userRepository,
                                  TaskStatusMachine statusMachine,
                                  GithubProperties properties) {
        this.apiService = apiService;
        this.linkRepository = linkRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.statusMachine = statusMachine;
        this.properties = properties;
    }

    // ------------------------------------------------------------------
    // PUSH：本地 → 远端
    // ------------------------------------------------------------------

    /**
     * 把一个任务推成（或者更新）GitHub Issue。
     *
     * @param taskId   任务 ID
     * @param operator 操作人（当前登录用户，用于日志和创建人）
     */
    @Transactional
    public GithubSyncResult pushTask(Long taskId, String operator) {
        BizTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new BizException(ErrorCode.TASK_NOT_FOUND));

        GithubIssueLink link = linkRepository.findByTaskId(taskId).orElse(null);
        String repoFullName = link != null ? link.getRepoFullName() : properties.repoFullName();
        String[] parts = splitRepo(repoFullName);

        String title = "[" + task.getPriority().getLabel() + "] " + task.getTitle();
        String body = buildIssueBody(task);
        String state = toGithubState(task.getStatus());

        GithubIssueView issue;
        String action;
        if (link == null) {
            issue = apiService.createIssue(parts[0], parts[1], title, body, List.of("taskhub"));
            action = "CREATED";
        } else {
            issue = apiService.updateIssue(parts[0], parts[1], link.getIssueNumber().intValue(),
                    title, body, state);
            action = "UPDATED";
        }

        GithubIssueLink saved = link == null ? new GithubIssueLink() : link;
        saved.setTask(task);
        saved.setRepoFullName(repoFullName);
        saved.setIssueNumber(issue.number().longValue());
        saved.setIssueState(issue.state());
        saved.setIssueUrl(issue.htmlUrl());
        saved.setSyncState(GithubSyncState.SYNCED);
        saved.setLastSyncedAt(LocalDateTime.now());
        linkRepository.save(saved);

        log.info("任务 #{} 已推送到 GitHub {}#{}（{}）", taskId, repoFullName, issue.number(), action);

        return new GithubSyncResult("PUSH", true, "任务已同步到 GitHub",
                List.of(new GithubSyncResult.SyncDetail(
                        taskId, issue.number(), issue.htmlUrl(), action,
                        action.equals("CREATED") ? "已新建 GitHub Issue" : "已更新 GitHub Issue")));
    }

    /**
     * 把所有「已关联」的任务批量推送到 GitHub。
     *
     * <p><b>部分失败不中断：</b>一条失败不影响其它条目，最后在结果里逐条说明。
     */
    @Transactional
    public GithubSyncResult pushAll(String operator) {
        List<GithubIssueLink> links = linkRepository.findAllWithTask();
        List<GithubSyncResult.SyncDetail> details = new ArrayList<>();
        int failed = 0;

        for (GithubIssueLink link : links) {
            try {
                GithubSyncResult single = pushTask(link.getTask().getId(), operator);
                details.addAll(single.details());
            } catch (Exception e) {
                failed++;
                details.add(new GithubSyncResult.SyncDetail(
                        link.getTask().getId(), link.getIssueNumber().intValue(), link.getIssueUrl(),
                        "FAILED", e.getMessage()));
            }
        }
        return new GithubSyncResult("PUSH_ALL", failed == 0,
                "共处理 " + links.size() + " 条，失败 " + failed + " 条", details);
    }

    // ------------------------------------------------------------------
    // PULL：远端 → 本地
    // ------------------------------------------------------------------

    /**
     * 把一个 GitHub Issue 拉成（或者更新）本地任务。
     *
     * @param issueNumber Issue 编号
     * @param operator    操作人，创建任务时作为创建人
     */
    @Transactional
    public GithubSyncResult pullIssue(Integer issueNumber, String operator) {
        String repoFullName = properties.repoFullName();
        String[] parts = splitRepo(repoFullName);

        GithubIssueView issue = apiService.getIssue(parts[0], parts[1], issueNumber);
        if (issue == null) {
            throw new BizException(ErrorCode.GITHUB_REQUEST_FAILED, "GitHub 上不存在 Issue #" + issueNumber);
        }

        GithubIssueLink link = linkRepository
                .findByRepoFullNameAndIssueNumber(repoFullName, issueNumber.longValue())
                .orElse(null);

        String action;
        String message;
        BizTask task;
        if (link == null) {
            task = createTaskFromIssue(issue, operator);
            action = "CREATED";
            message = "已从 GitHub Issue 创建本地任务 #" + task.getId();
        } else {
            task = link.getTask();
            action = "UPDATED";
            message = updateTaskFromIssue(task, issue);
        }

        GithubIssueLink saved = link == null ? new GithubIssueLink() : link;
        saved.setTask(task);
        saved.setRepoFullName(repoFullName);
        saved.setIssueNumber(issueNumber.longValue());
        saved.setIssueState(issue.state());
        saved.setIssueUrl(issue.htmlUrl());
        saved.setSyncState(GithubSyncState.SYNCED);
        saved.setLastSyncedAt(LocalDateTime.now());
        linkRepository.save(saved);

        log.info("GitHub Issue #{} 已拉取到本地任务 #{}（{}）", issueNumber, task.getId(), action);

        return new GithubSyncResult("PULL", true, message,
                List.of(new GithubSyncResult.SyncDetail(
                        task.getId(), issueNumber, issue.htmlUrl(), action, message)));
    }

    // ------------------------------------------------------------------
    // DIFF / 查询
    // ------------------------------------------------------------------

    /**
     * 比对本地任务和远端 Issue，找出谁更新。
     *
     * <p>判断依据：把「本地任务的更新时间」和「远端 Issue 的更新时间」
     * 分别和「上次同步时间」比较。
     */
    @Transactional(readOnly = true)
    public List<GithubSyncDiffItem> diff() {
        List<GithubIssueLink> links = linkRepository.findAllWithTask();
        List<GithubSyncDiffItem> items = new ArrayList<>();

        for (GithubIssueLink link : links) {
            BizTask task = link.getTask();
            String[] parts = splitRepo(link.getRepoFullName());

            GithubIssueView issue = apiService.getIssue(parts[0], parts[1], link.getIssueNumber().intValue());
            if (issue == null) {
                continue;
            }

            String type = classify(task, issue, link.getLastSyncedAt());
            items.add(new GithubSyncDiffItem(
                    task.getId(),
                    task.getTitle(),
                    task.getStatus().name(),
                    issue.number(),
                    issue.title(),
                    issue.state(),
                    issue.htmlUrl(),
                    type,
                    task.getUpdatedAt(),
                    issue.updatedAt(),
                    link.getLastSyncedAt()));
        }
        return items;
    }

    /** 全部关联关系。 */
    @Transactional(readOnly = true)
    public List<GithubIssueLinkView> listLinks() {
        return linkRepository.findAllWithTask().stream()
                .map(this::toLinkView)
                .toList();
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    /**
     * 判断这条关联当前是「谁比谁新」。
     *
     * @return LOCAL_AHEAD / REMOTE_AHEAD / CONFLICT / IN_SYNC
     */
    private String classify(BizTask task, GithubIssueView issue, LocalDateTime lastSyncedAt) {
        boolean localChanged = lastSyncedAt == null || task.getUpdatedAt() == null
                || task.getUpdatedAt().isAfter(lastSyncedAt);
        boolean remoteChanged = lastSyncedAt == null || issue.updatedAt() == null
                || issue.updatedAt().isAfter(lastSyncedAt.atZone(java.time.ZoneId.systemDefault())
                        .toInstant());

        if (localChanged && remoteChanged) {
            return "CONFLICT";
        }
        if (localChanged) {
            return "LOCAL_AHEAD";
        }
        if (remoteChanged) {
            return "REMOTE_AHEAD";
        }
        return "IN_SYNC";
    }

    /** 用 Issue 的内容创建一个本地任务。 */
    private BizTask createTaskFromIssue(GithubIssueView issue, String operator) {
        SysUser creator = userRepository.findByUsernameWithRoles(operator)
                .orElseThrow(() -> new BizException(ErrorCode.USER_NOT_FOUND));

        BizTask task = new BizTask();
        task.setTitle(stripTaskhubMarker(issue.title()));
        task.setContent(issue.body());
        task.setStatus(TaskStatus.TODO);
        task.setCreator(creator);
        return taskRepository.save(task);
    }

    /**
     * 用 Issue 的内容更新已有任务。
     *
     * @return 给调用方看的说明文字
     */
    private String updateTaskFromIssue(BizTask task, GithubIssueView issue) {
        task.setTitle(stripTaskhubMarker(issue.title()));
        if (issue.body() != null && !issue.body().isBlank()) {
            task.setContent(issue.body());
        }

        TaskStatus target = toTaskStatus(issue.state(), task.getStatus());
        String message = "已更新本地任务 #" + task.getId();
        if (target != task.getStatus()) {
            if (statusMachine.canTransfer(task.getStatus(), target)) {
                task.setStatus(target);
                if (target == TaskStatus.DONE) {
                    task.setFinishedAt(LocalDateTime.now());
                }
                message = "已更新本地任务 #" + task.getId() + "，状态 → " + target.getLabel();
            } else {
                // 状态机不允许的流转不硬改，交给人决定
                message = "已更新本地任务 #" + task.getId()
                        + "，但状态保持「" + task.getStatus().getLabel() + "」"
                        + "（不允许流转到「" + target.getLabel() + "」）";
            }
        }
        taskRepository.save(task);
        return message;
    }

    /** 组装推送到 GitHub 的 Issue 正文。 */
    private String buildIssueBody(BizTask task) {
        return TASKHUB_MARKER_PREFIX + task.getId() + TASKHUB_MARKER_SUFFIX + "\n"
                + "**来源**：TaskHub 任务 #" + task.getId() + "\n\n"
                + "**本地状态**：" + task.getStatus().getLabel() + "\n\n"
                + "**优先级**：" + task.getPriority().getLabel() + "\n\n"
                + "---\n\n"
                + (task.getContent() == null ? "" : task.getContent());
    }

    /** 去掉标题里的 TaskHub 标记前缀（pull 回来时用）。 */
    private String stripTaskhubMarker(String title) {
        if (title == null) {
            return "（无标题）";
        }
        return title.replaceAll("^\\[[^\\]]*]\\s*", "").trim();
    }

    /** 任务状态 → GitHub Issue 状态。 */
    private String toGithubState(TaskStatus status) {
        return (status == TaskStatus.DONE || status == TaskStatus.CANCELED) ? "closed" : "open";
    }

    /** GitHub Issue 状态 → 任务状态。 */
    private TaskStatus toTaskStatus(String issueState, TaskStatus current) {
        if ("closed".equals(issueState)) {
            return TaskStatus.DONE;
        }
        return current == null ? TaskStatus.TODO : current;
    }

    /** 把 {@code owner/repo} 拆成两段。 */
    private String[] splitRepo(String repoFullName) {
        int slash = repoFullName.indexOf('/');
        if (slash <= 0 || slash == repoFullName.length() - 1) {
            throw new BizException(ErrorCode.GITHUB_NOT_CONFIGURED,
                    "仓库名格式不对（应为 owner/repo），当前：" + repoFullName);
        }
        return new String[]{repoFullName.substring(0, slash), repoFullName.substring(slash + 1)};
    }

    private GithubIssueLinkView toLinkView(GithubIssueLink link) {
        BizTask task = link.getTask();
        return new GithubIssueLinkView(
                link.getId(),
                task == null ? null : task.getId(),
                task == null ? null : task.getTitle(),
                task == null ? null : task.getStatus().name(),
                link.getRepoFullName(),
                link.getIssueNumber().intValue(),
                link.getIssueState(),
                link.getIssueUrl(),
                link.getSyncState().name(),
                link.getSyncState().getLabel(),
                link.getLastSyncedAt());
    }
}
