package com.example.taskhub.modules.github.service;

import com.example.taskhub.modules.github.config.GithubProperties;
import com.example.taskhub.modules.github.entity.GithubIssueLink;
import com.example.taskhub.modules.github.entity.GithubSyncState;
import com.example.taskhub.modules.github.repository.GithubIssueLinkRepository;
import com.example.taskhub.modules.task.entity.BizTask;
import com.example.taskhub.modules.task.entity.TaskStatus;
import com.example.taskhub.modules.task.repository.BizTaskRepository;
import com.example.taskhub.modules.task.service.TaskStatusMachine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GitHub Webhook 的单元测试。
 *
 * <p><b>测的是安全边界：</b>
 * <ul>
 *   <li>签名对的请求才放行；</li>
 *   <li>签名错的、没配 secret 的，一律拒绝；</li>
 *   <li>收到「Issue 被关闭」事件时，本地任务要跟着变成已完成。</li>
 * </ul>
 *
 * <p><b>签名怎么算：</b>GitHub 的规则是
 * {@code HMAC-SHA256(secret, 原始请求体)} 再转成小写十六进制，
 * 放在 {@code X-Hub-Signature-256: sha256=<hex>} 头里。
 */
@ExtendWith(MockitoExtension.class)
class GithubWebhookServiceTest {

    private static final String SECRET = "test-webhook-secret";

    @Mock
    private GithubIssueLinkRepository linkRepository;

    @Mock
    private BizTaskRepository taskRepository;

    /**
     * 状态机用<b>真实实例</b>，不用 mock。
     *
     * <p>原因：mock 的 boolean 方法默认返回 {@code false}，
     * 一旦这里拿到的是 mock，「能不能流转到已完成」就永远是否，
     * 测试会假失败。这里要测的恰恰是状态机的真实规则，所以必须用真家伙。
     */
    private final TaskStatusMachine statusMachine = new TaskStatusMachine();

    private GithubProperties properties;
    private GithubWebhookService service;

    @BeforeEach
    void setUp() {
        properties = new GithubProperties();
        properties.setWebhookSecret(SECRET);
        properties.setOwner("ZhSMM");
        properties.setRepo("taskhub");
        service = new GithubWebhookService(properties, linkRepository, taskRepository, statusMachine);
    }

    @Test
    @DisplayName("签名正确：校验通过")
    void verifySignatureAcceptsValidSignature() {
        byte[] payload = "{\"action\":\"closed\"}".getBytes(StandardCharsets.UTF_8);

        assertThat(service.verifySignature(payload, "sha256=" + sign(payload, SECRET))).isTrue();
    }

    @Test
    @DisplayName("签名错误：校验不通过")
    void verifySignatureRejectsWrongSignature() {
        byte[] payload = "{\"action\":\"closed\"}".getBytes(StandardCharsets.UTF_8);

        assertThat(service.verifySignature(payload, "sha256=" + sign(payload, "另一个secret"))).isFalse();
    }

    @Test
    @DisplayName("请求体被改过：签名对不上（这正是「必须用原始字节」的原因）")
    void verifySignatureRejectsTamperedPayload() {
        byte[] origin = "{\"action\":\"closed\"}".getBytes(StandardCharsets.UTF_8);
        String signature = "sha256=" + sign(origin, SECRET);
        byte[] tampered = "{\"action\":\"opened\"}".getBytes(StandardCharsets.UTF_8);

        assertThat(service.verifySignature(tampered, signature)).isFalse();
    }

    @Test
    @DisplayName("缺少签名头 / 没配 secret：都拒绝")
    void verifySignatureRejectsMissingHeaderOrSecret() {
        byte[] payload = "{}".getBytes(StandardCharsets.UTF_8);

        assertThat(service.verifySignature(payload, null)).isFalse();
        assertThat(service.verifySignature(payload, "not-a-signature")).isFalse();

        properties.setWebhookSecret("");
        assertThat(service.verifySignature(payload, "sha256=" + sign(payload, SECRET))).isFalse();
    }

    @Test
    @DisplayName("收到 Issue 关闭事件：本地任务状态变为已完成")
    void handleClosedIssueEventMarksTaskDone() {
        BizTask task = new BizTask();
        task.setId(12L);
        task.setTitle("来自 GitHub 的任务");
        task.setStatus(TaskStatus.DOING);

        GithubIssueLink link = new GithubIssueLink();
        link.setId(1L);
        link.setTask(task);
        link.setRepoFullName("ZhSMM/taskhub");
        link.setIssueNumber(7L);
        link.setIssueState("open");
        link.setSyncState(GithubSyncState.SYNCED);

        when(linkRepository.findByRepoFullNameAndIssueNumber("ZhSMM/taskhub", 7L))
                .thenReturn(Optional.of(link));
        when(taskRepository.save(any(BizTask.class))).thenAnswer(inv -> inv.getArgument(0));

        String message = service.handleEvent("issues", payload());

        assertThat(message).contains("action=closed");
        assertThat(task.getStatus()).isEqualTo(TaskStatus.DONE);
        assertThat(task.getFinishedAt()).isNotNull();
        assertThat(link.getIssueState()).isEqualTo("closed");
        verify(taskRepository).save(any(BizTask.class));
    }

    @Test
    @DisplayName("本地没有关联记录：不改任何数据，只返回提示")
    void ignoresEventWhenNoLinkExists() {
        when(linkRepository.findByRepoFullNameAndIssueNumber("ZhSMM/taskhub", 7L))
                .thenReturn(Optional.empty());

        String message = service.handleEvent("issues", payload());

        assertThat(message).contains("没有该 Issue 的关联记录");
        verify(taskRepository, never()).save(any(BizTask.class));
    }

    @Test
    @DisplayName("事件类型不认识：直接忽略")
    void ignoresUnsupportedEventType() {
        String message = service.handleEvent("push", payload());

        assertThat(message).contains("暂不处理事件类型");
        verify(linkRepository, never()).findByRepoFullNameAndIssueNumber(any(), any());
    }

    /** 一个 GitHub「Issue 被关闭」的真实事件体（字段名与 GitHub 官方文档一致）。 */
    private byte[] payload() {
        return """
                {
                  "action": "closed",
                  "issue": {
                    "number": 7,
                    "title": "来自 GitHub 的任务",
                    "state": "closed",
                    "html_url": "https://github.com/ZhSMM/taskhub/issues/7"
                  },
                  "repository": {
                    "full_name": "ZhSMM/taskhub"
                  }
                }
                """.getBytes(StandardCharsets.UTF_8);
    }

    /** 按 GitHub 的规则计算签名。 */
    private String sign(byte[] payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
