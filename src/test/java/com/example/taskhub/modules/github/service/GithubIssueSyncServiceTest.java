package com.example.taskhub.modules.github.service;

import com.example.taskhub.modules.github.config.GithubProperties;
import com.example.taskhub.modules.github.dto.GithubIssueView;
import com.example.taskhub.modules.github.dto.GithubSyncResult;
import com.example.taskhub.modules.github.entity.GithubIssueLink;
import com.example.taskhub.modules.github.entity.GithubSyncState;
import com.example.taskhub.modules.github.repository.GithubIssueLinkRepository;
import com.example.taskhub.modules.task.entity.BizTask;
import com.example.taskhub.modules.task.entity.TaskPriority;
import com.example.taskhub.modules.task.entity.TaskStatus;
import com.example.taskhub.modules.task.repository.BizTaskRepository;
import com.example.taskhub.modules.task.service.TaskStatusMachine;
import com.example.taskhub.modules.user.entity.SysUser;
import com.example.taskhub.modules.user.repository.SysUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 「任务 ↔ Issue」同步逻辑的单元测试。
 *
 * <p><b>测的是什么：</b>
 * <ul>
 *   <li>没关联过 → 新建 Issue；关联过 → 更新 Issue；</li>
 *   <li>拉取时能正确创建本地任务；</li>
 *   <li><b>状态映射</b>：DONE → Issue closed；</li>
 *   <li>状态机不允许的流转（比如 TODO 直接变 DONE）不会被硬改。</li>
 * </ul>
 *
 * <p>这里把 {@link GithubApiService} 整个 mock 掉，
 * 只测「我们怎么决定调什么、怎么存关联关系」。
 */
@ExtendWith(MockitoExtension.class)
class GithubIssueSyncServiceTest {

    @Mock
    private GithubApiService apiService;

    @Mock
    private GithubIssueLinkRepository linkRepository;

    @Mock
    private BizTaskRepository taskRepository;

    @Mock
    private SysUserRepository userRepository;

    private TaskStatusMachine statusMachine;
    private GithubProperties properties;
    private GithubIssueSyncService service;

    @BeforeEach
    void setUp() {
        statusMachine = new TaskStatusMachine();
        properties = new GithubProperties();
        properties.setOwner("ZhSMM");
        properties.setRepo("taskhub");
        properties.setToken("test-token");
        service = new GithubIssueSyncService(apiService, linkRepository, taskRepository,
                userRepository, statusMachine, properties);
    }

    @Test
    @DisplayName("推送任务：还没关联过 → 新建 GitHub Issue，并记下关联关系")
    void pushCreatesIssueWhenNoLinkExists() {
        BizTask task = task();
        task.setStatus(TaskStatus.DOING);

        when(taskRepository.findById(12L)).thenReturn(Optional.of(task));
        when(linkRepository.findByTaskId(12L)).thenReturn(Optional.empty());
        when(apiService.createIssue(eq("ZhSMM"), eq("taskhub"), anyString(), anyString(), any()))
                .thenReturn(new GithubIssueView(7, "标题", "open", "正文",
                        "https://github.com/ZhSMM/taskhub/issues/7", null, List.of(), List.of(),
                        0, null, null, null, null));
        when(linkRepository.save(any(GithubIssueLink.class))).thenAnswer(inv -> inv.getArgument(0));

        GithubSyncResult result = service.pushTask(12L, "admin");

        assertThat(result.success()).isTrue();
        assertThat(result.details()).hasSize(1);
        assertThat(result.details().get(0).action()).isEqualTo("CREATED");
        assertThat(result.details().get(0).issueNumber()).isEqualTo(7);

        ArgumentCaptor<GithubIssueLink> captor = ArgumentCaptor.forClass(GithubIssueLink.class);
        verify(linkRepository).save(captor.capture());
        GithubIssueLink saved = captor.getValue();
        assertThat(saved.getIssueNumber()).isEqualTo(7L);
        assertThat(saved.getRepoFullName()).isEqualTo("ZhSMM/taskhub");
        assertThat(saved.getSyncState()).isEqualTo(GithubSyncState.SYNCED);
    }

    @Test
    @DisplayName("推送任务：已经关联过 → 更新 Issue，而不是再建一个")
    void pushUpdatesExistingIssue() {
        BizTask task = task();
        GithubIssueLink link = new GithubIssueLink();
        link.setTask(task);
        link.setRepoFullName("ZhSMM/taskhub");
        link.setIssueNumber(7L);

        when(taskRepository.findById(12L)).thenReturn(Optional.of(task));
        when(linkRepository.findByTaskId(12L)).thenReturn(Optional.of(link));
        when(apiService.updateIssue(eq("ZhSMM"), eq("taskhub"), eq(7), any(), any(), anyString()))
                .thenReturn(new GithubIssueView(7, "标题", "open", "正文",
                        "https://github.com/ZhSMM/taskhub/issues/7", null, List.of(), List.of(),
                        0, null, null, null, null));
        when(linkRepository.save(any(GithubIssueLink.class))).thenAnswer(inv -> inv.getArgument(0));

        GithubSyncResult result = service.pushTask(12L, "admin");

        assertThat(result.details().get(0).action()).isEqualTo("UPDATED");
        verify(apiService, never()).createIssue(anyString(), anyString(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("推送已完成的任务：Issue 状态应该是 closed")
    void pushDoneTaskClosesIssue() {
        BizTask task = task();
        task.setStatus(TaskStatus.DONE);

        GithubIssueLink link = new GithubIssueLink();
        link.setTask(task);
        link.setRepoFullName("ZhSMM/taskhub");
        link.setIssueNumber(7L);

        when(taskRepository.findById(12L)).thenReturn(Optional.of(task));
        when(linkRepository.findByTaskId(12L)).thenReturn(Optional.of(link));
        when(apiService.updateIssue(eq("ZhSMM"), eq("taskhub"), eq(7), any(), any(), eq("closed")))
                .thenReturn(new GithubIssueView(7, "标题", "closed", "正文",
                        "https://github.com/ZhSMM/taskhub/issues/7", null, List.of(), List.of(),
                        0, null, null, null, null));
        when(linkRepository.save(any(GithubIssueLink.class))).thenAnswer(inv -> inv.getArgument(0));

        service.pushTask(12L, "admin");

        verify(apiService).updateIssue(eq("ZhSMM"), eq("taskhub"), eq(7), any(), any(), eq("closed"));
    }

    @Test
    @DisplayName("拉取 Issue：本地没有关联 → 创建一个新任务")
    void pullCreatesLocalTask() {
        GithubIssueView issue = new GithubIssueView(7, "从 GitHub 来的任务", "open", "正文内容",
                "https://github.com/ZhSMM/taskhub/issues/7", null, List.of(), List.of(),
                0, null, null, null, null);

        SysUser admin = new SysUser();
        admin.setId(1L);
        admin.setUsername("admin");

        when(apiService.getIssue("ZhSMM", "taskhub", 7)).thenReturn(issue);
        when(linkRepository.findByRepoFullNameAndIssueNumber("ZhSMM/taskhub", 7L))
                .thenReturn(Optional.empty());
        when(userRepository.findByUsernameWithRoles("admin")).thenReturn(Optional.of(admin));
        when(taskRepository.save(any(BizTask.class))).thenAnswer(inv -> {
            BizTask saved = inv.getArgument(0);
            saved.setId(99L);
            return saved;
        });
        when(linkRepository.save(any(GithubIssueLink.class))).thenAnswer(inv -> inv.getArgument(0));

        GithubSyncResult result = service.pullIssue(7, "admin");

        assertThat(result.success()).isTrue();
        assertThat(result.details().get(0).action()).isEqualTo("CREATED");
        assertThat(result.details().get(0).taskId()).isEqualTo(99L);

        ArgumentCaptor<BizTask> captor = ArgumentCaptor.forClass(BizTask.class);
        verify(taskRepository).save(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("从 GitHub 来的任务");
        assertThat(captor.getValue().getStatus()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    @DisplayName("拉取已关闭的 Issue：本地任务状态不允许直接变 DONE 时保持原状")
    void pullSkipsIllegalStatusTransition() {
        BizTask task = task();
        task.setStatus(TaskStatus.TODO); // TODO 不允许直接流转到 DONE

        GithubIssueLink link = new GithubIssueLink();
        link.setTask(task);
        link.setRepoFullName("ZhSMM/taskhub");
        link.setIssueNumber(7L);

        GithubIssueView issue = new GithubIssueView(7, "标题", "closed", "正文",
                "https://github.com/ZhSMM/taskhub/issues/7", null, List.of(), List.of(),
                0, null, null, null, null);

        when(apiService.getIssue("ZhSMM", "taskhub", 7)).thenReturn(issue);
        when(linkRepository.findByRepoFullNameAndIssueNumber("ZhSMM/taskhub", 7L))
                .thenReturn(Optional.of(link));
        when(taskRepository.save(any(BizTask.class))).thenAnswer(inv -> inv.getArgument(0));
        when(linkRepository.save(any(GithubIssueLink.class))).thenAnswer(inv -> inv.getArgument(0));

        GithubSyncResult result = service.pullIssue(7, "admin");

        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
        assertThat(result.details().get(0).message()).contains("不允许流转");
    }

    @Test
    @DisplayName("拉取已关闭的 Issue：状态允许时正常置为已完成")
    void pullUpdatesStatusWhenTransitionAllowed() {
        BizTask task = task();
        task.setStatus(TaskStatus.REVIEW); // REVIEW → DONE 是允许的

        GithubIssueLink link = new GithubIssueLink();
        link.setTask(task);
        link.setRepoFullName("ZhSMM/taskhub");
        link.setIssueNumber(7L);

        GithubIssueView issue = new GithubIssueView(7, "标题", "closed", "正文",
                "https://github.com/ZhSMM/taskhub/issues/7", null, List.of(), List.of(),
                0, null, null, null, null);

        when(apiService.getIssue("ZhSMM", "taskhub", 7)).thenReturn(issue);
        when(linkRepository.findByRepoFullNameAndIssueNumber("ZhSMM/taskhub", 7L))
                .thenReturn(Optional.of(link));
        when(taskRepository.save(any(BizTask.class))).thenAnswer(inv -> inv.getArgument(0));
        when(linkRepository.save(any(GithubIssueLink.class))).thenAnswer(inv -> inv.getArgument(0));

        service.pullIssue(7, "admin");

        assertThat(task.getStatus()).isEqualTo(TaskStatus.DONE);
        assertThat(task.getFinishedAt()).isNotNull();
    }

    private BizTask task() {
        BizTask task = new BizTask();
        task.setId(12L);
        task.setTitle("完成 TaskHub 学习工程");
        task.setContent("按 README 实现一遍");
        task.setStatus(TaskStatus.DOING);
        task.setPriority(TaskPriority.HIGH);
        return task;
    }
}
