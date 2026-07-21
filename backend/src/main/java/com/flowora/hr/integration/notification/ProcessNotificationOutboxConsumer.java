package com.flowora.hr.integration.notification;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.notification.service.NotificationApplicationService;
import com.flowora.hr.modules.notification.service.NotificationSendCommand;
import com.flowora.hr.modules.notification.service.NotificationSendReceipt;
import com.flowora.hr.modules.process.event.ProcessOutboxMessage;
import com.flowora.hr.modules.process.event.ProcessTaskEscalatedEvent;
import com.flowora.hr.modules.process.event.ProcessTaskUrgedEvent;
import com.flowora.hr.modules.process.port.ProcessOutboxConsumer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
@ConditionalOnProperty(prefix = "process.notification", name = "enabled", havingValue = "true")
public class ProcessNotificationOutboxConsumer implements ProcessOutboxConsumer {
    static final String TASK_URGED = "PROCESS_URGE";
    static final String TASK_ESCALATED = "PROCESS_ESCALATED";
    private static final String PROCESS_TASK = "PROCESS_TASK";
    private static final String PROCESS = "PROCESS";
    private static final String HIGH = "HIGH";
    private static final String ACCEPTED = "ACCEPTED";
    private static final Set<String> SUPPORTED_TYPES = Set.of(TASK_URGED, TASK_ESCALATED);

    private final NotificationApplicationService notificationService;
    private final ObjectMapper objectMapper;

    public ProcessNotificationOutboxConsumer(NotificationApplicationService notificationService,
                                             ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @Override
    public Set<String> supportedEventTypes() {
        return SUPPORTED_TYPES;
    }

    @Override
    public void consume(ProcessOutboxMessage message) {
        requireEnvelope(message);
        NotificationSendCommand command = switch (message.eventType()) {
            case TASK_URGED -> urged(message);
            case TASK_ESCALATED -> escalated(message);
            default -> throw new IllegalArgumentException("不支持的审批通知事件类型");
        };
        NotificationSendReceipt receipt = notificationService.send(command);
        if (receipt == null || !Objects.equals(message.eventId(), receipt.requestId())
                || !ACCEPTED.equals(receipt.status())) {
            throw new IllegalStateException("通知中心未确认受理审批事件");
        }
    }

    private NotificationSendCommand urged(ProcessOutboxMessage message) {
        ProcessTaskUrgedEvent event = payload(message, ProcessTaskUrgedEvent.class);
        requireIdentity(message, event.eventId(), event.taskId());
        return command(message.eventId(), TASK_URGED, event.receiverUserIds(), event.instanceId(), Map.of(
                "title", required(event.title(), "审批标题"),
                "applicantName", required(event.applicantName(), "申请人名称"),
                "urgeCount", String.valueOf(event.urgeCount()),
                "processType", required(event.processType(), "流程类型")
        ));
    }

    private NotificationSendCommand escalated(ProcessOutboxMessage message) {
        ProcessTaskEscalatedEvent event = payload(message, ProcessTaskEscalatedEvent.class);
        requireIdentity(message, event.eventId(), event.taskId());
        return command(message.eventId(), TASK_ESCALATED, event.receiverUserIds(), event.instanceId(), Map.of(
                "title", required(event.title(), "审批标题"),
                "dueTime", time(event.dueTime(), "任务到期时间"),
                "escalatedAt", time(event.escalatedAt(), "升级时间"),
                "processType", required(event.processType(), "流程类型")
        ));
    }

    private NotificationSendCommand command(String eventId, String templateCode, List<Long> receiverUserIds,
                                            Long instanceId, Map<String, String> variables) {
        if (receiverUserIds == null || receiverUserIds.isEmpty()
                || receiverUserIds.stream().anyMatch(Objects::isNull) || instanceId == null) {
            throw new IllegalArgumentException("审批通知缺少接收人或流程实例标识");
        }
        return new NotificationSendCommand(eventId, templateCode,
                receiverUserIds.stream().distinct().toList(), variables,
                PROCESS, instanceId, HIGH);
    }

    private void requireEnvelope(ProcessOutboxMessage message) {
        if (message == null || message.eventId() == null || message.eventId().isBlank()
                || message.payloadJson() == null || message.payloadJson().isBlank()
                || !PROCESS_TASK.equals(message.aggregateType())) {
            throw new IllegalArgumentException("审批通知事件信封不完整");
        }
    }

    private void requireIdentity(ProcessOutboxMessage message, String payloadEventId, Long taskId) {
        if (!Objects.equals(message.eventId(), payloadEventId)
                || taskId == null || !Objects.equals(message.aggregateId(), String.valueOf(taskId))) {
            throw new IllegalArgumentException("审批通知事件信封与负载标识不一致");
        }
    }

    private <T> T payload(ProcessOutboxMessage message, Class<T> type) {
        try {
            return objectMapper.readValue(message.payloadJson(), type);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("审批通知事件负载无法解析", exception);
        }
    }

    private String required(String value, String fieldName) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + "不能为空");
        return value;
    }

    private String time(LocalDateTime value, String fieldName) {
        if (value == null) throw new IllegalArgumentException(fieldName + "不能为空");
        return value.toString();
    }
}
