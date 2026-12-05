package com.example.taskhub.modules.github.service;

import com.example.taskhub.common.api.ErrorCode;
import com.example.taskhub.common.exception.BizException;
import com.example.taskhub.modules.github.config.GithubProperties;
import com.example.taskhub.modules.github.entity.GithubIssueLink;
import com.example.taskhub.modules.github.entity.GithubSyncState;
import com.example.taskhub.modules.github.repository.GithubIssueLinkRepository;
import com.example.taskhub.modules.task.entity.BizTask;
import com.example.taskhub.modules.task.entity.TaskStatus;
import com.example.taskhub.modules.task.repository.BizTaskRepository;
import com.example.taskhub.modules.task.service.TaskStatusMachine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;

/**
 * GitHub Webhook 事件的接收与处理。
 *
 * <p>在架构中的位置：modules/github 模块的业务层。
 *
 * <p><b>Webhook 是什么：</b>
 * 「轮询」是客户端每隔几分钟问一次服务器「有变化吗」；「Webhook」是反过来的——
 * GitHub 上发生事情时，GitHub 主动把事件 POST 到我们指定的 URL。
 * 对本工程来说最有用的是 {@code issues} 事件：有人在 GitHub 上关了 Issue，
 * 本地对应的任务应该自动变成「已完成」。
 *
 * <p><b>安全关键点：签名校验。</b>
 * Webhook 是个公开的 HTTP 入口，任何人都能往里发请求。
 * GitHub 的做法是：双方约定一个 secret，每次推送时 GitHub 用它对请求体做一次
 * HMAC-SHA256，把结果放在 {@code X-Hub-Signature-256} 头里。
 * 我们用同样的算法算一遍，对不上就拒绝——这样伪造请求的人因为没有 secret 就无法通过校验。
 *
 * <p><b>必须用「原始字节」校验，不能用解析后的 JSON：</b>
 * 签名是对 HTTP 请求体逐字节算的，只要做过任何格式化（哪怕只是换了个缩进），
 * 算出来的签名就对不上。所以 Controller 里要把请求体读成 {@code byte[]} 再传进来。
 *
 * <p><b>常量时间比较：</b>
 * 校验签名时用 {@link MessageDigest#isEqual} 而不是 {@code equals}，
 * 因为后者一旦遇到第一个不同的字节就返回，攻击者可以通过测量响应时间
 * 逐字节猜出正确签名。
 */
@Service
public class GithubWebhookService {

    private static final Logger log = LoggerFactory.getLogger(GithubWebhookService.class);

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String SIGNATURE_PREFIX = "sha256=";

    private final GithubProperties properties;
    private final GithubIssueLinkRepository linkRepository;
    private final BizTaskRepository taskRepository;
    private final TaskStatusMachine statusMachine;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    public GithubWebhookService(GithubProperties properties,
                                GithubIssueLinkRepository linkRepository,
                                BizTaskRepository taskRepository,
                                TaskStatusMachine statusMachine) {
        this.properties = properties;
        this.linkRepository = linkRepository;
        this.taskRepository = taskRepository;
        this.statusMachine = statusMachine;
    }

    /**
     * 校验 GitHub 的签名。
     *
     * @param payload          原始请求体字节
     * @param signatureHeader  请求头 {@code X-Hub-Signature-256} 的值
     * @return true=签名正确
     */
    public boolean verifySignature(byte[] payload, String signatureHeader) {
        String secret = properties.getWebhookSecret();
        if (secret == null || secret.isBlank()) {
            // 没配 secret 就没法校验。为了安全默认拒绝，而不是「没配就放行」。
            log.warn("未配置 GITHUB_WEBHOOK_SECRET，无法校验 Webhook 签名");
            return false;
        }
        if (signatureHeader == null || !signatureHeader.startsWith(SIGNATURE_PREFIX)) {
            return false;
        }
        String expected = sign(payload, secret);
        String actual = signatureHeader.substring(SIGNATURE_PREFIX.length());
        // 常量时间比较，避免通过响应时间侧信道逐字节猜签名
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 用 secret 对请求体做 HMAC-SHA256 签名，返回十六进制字符串。
     *
     * <p>GitHub 的官方实现用的是 {@code sha256=} 前缀 + 小写十六进制，
     * 这里必须完全一致，否则校验永远不通过。
     */
    private String sign(byte[] payload, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(payload));
        } catch (Exception e) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "计算 Webhook 签名失败：" + e.getMessage());
        }
    }

    /**
     * 处理一个 Webhook 事件。
     *
     * @param event       请求头 {@code X-GitHub-Event} 的值，例如 {@code issues}
     * @param payload     原始请求体
     * @return 处理结果说明（会返回给 GitHub，方便排查）
     */
    @Transactional
    public String handleEvent(String event, byte[] payload) {
        if (event == null || event.isBlank()) {
            return "缺少 X-GitHub-Event 头，已忽略";
        }
        if (!"issues".equals(event)) {
            return "暂不处理事件类型：" + event;
        }

        JsonNode root = jsonMapper.readTree(payload);
        String action = text(root, "action");
        JsonNode issueNode = root.get("issue");
        String repoFullName = text(root.path("repository"), "full_name");
        if (issueNode == null || repoFullName == null) {
            return "事件体里没有 issue 或 repository，已忽略";
        }
        Integer number = issueNode.path("number").isNumber() ? issueNode.path("number").asInt() : null;
        if (number == null) {
            return "事件体里没有 issue.number，已忽略";
        }

        GithubIssueLink link = linkRepository
                .findByRepoFullNameAndIssueNumber(repoFullName, number.longValue())
                .orElse(null);
        if (link == null) {
            log.info("收到 GitHub Issue 事件，但本地没有关联记录，已忽略: {}#{}", repoFullName, number);
            return "本地没有该 Issue 的关联记录，未做任何修改（可调用 /api/github/sync/pull 手动导入）";
        }

        BizTask task = link.getTask();
        String issueState = text(issueNode, "state");
        String issueTitle = text(issueNode, "title");

        if ("closed".equals(issueState) && task.getStatus() != TaskStatus.DONE) {
            if (statusMachine.canTransfer(task.getStatus(), TaskStatus.DONE)) {
                task.setStatus(TaskStatus.DONE);
                task.setFinishedAt(LocalDateTime.now());
                taskRepository.save(task);
            } else {
                log.info("GitHub Issue #{} 已关闭，但本地任务 #{} 当前状态「{}」不允许直接流转为已完成",
                        number, task.getId(), task.getStatus().getLabel());
            }
        }

        link.setIssueState(issueState);
        link.setIssueUrl(text(issueNode, "html_url"));
        link.setSyncState(GithubSyncState.SYNCED);
        link.setLastSyncedAt(LocalDateTime.now());
        linkRepository.save(link);

        log.info("已处理 GitHub Issue 事件: action={}, {}#{}, 本地任务 #{}",
                action, repoFullName, number, task.getId());
        return "已处理：action=" + action + "，" + repoFullName + "#" + number + " → 本地任务 #" + task.getId();
    }

    /** 从 JSON 节点取字符串字段，取不到返回 null。 */
    private String text(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }
}
