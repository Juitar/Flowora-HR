package com.flowora.hr.integration.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.flowora.hr.modules.notification.service.NotificationApplicationService;
import com.flowora.hr.modules.notification.service.NotificationSendCommand;
import com.flowora.hr.modules.notification.service.NotificationSendReceipt;
import com.flowora.hr.modules.process.event.ProcessOutboxMessage;
import com.flowora.hr.modules.process.event.ProcessTaskEscalatedEvent;
import com.flowora.hr.modules.process.event.ProcessTaskUrgedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProcessNotificationOutboxConsumerTests {
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final NotificationApplicationService notifications = mock(NotificationApplicationService.class);
    private final ProcessNotificationOutboxConsumer consumer =
            new ProcessNotificationOutboxConsumer(notifications, objectMapper);

    @Test
    void staysUnregisteredUntilNotificationTemplatesAreReady() {
        contextRunner().run(context -> assertThat(context)
                .doesNotHaveBean(ProcessNotificationOutboxConsumer.class));
    }

    @Test
    void registersOnlyWhenNotificationDeliveryIsExplicitlyEnabled() {
        contextRunner().withPropertyValues("process.notification.enabled=true")
                .run(context -> assertThat(context)
                        .hasSingleBean(ProcessNotificationOutboxConsumer.class));
    }

    @Test
    void declaresOnlyPublicApprovalNotificationEvents() {
        assertEquals(Set.of("PROCESS_TASK_URGED", "PROCESS_TASK_ESCALATED"),
                consumer.supportedEventTypes());
    }

    @Test
    void deliversUrgeToTheCurrentAssigneeWithEventIdIdempotency() throws Exception {
        ProcessTaskUrgedEvent event = new ProcessTaskUrgedEvent("event-urge", 11L, 22L,
                "SHORT_LEAVE", "LEAVE-11", "请假审批", 31L, "申请人", 41L,
                LocalDateTime.of(2026, 7, 15, 10, 30), 2);
        ProcessOutboxMessage message = message(event.eventId(), event.taskId(),
                "PROCESS_TASK_URGED", objectMapper.writeValueAsString(event));
        when(notifications.send(org.mockito.ArgumentMatchers.any())).thenReturn(
                new NotificationSendReceipt(event.eventId(), List.of(51L), "ACCEPTED"));

        consumer.consume(message);

        ArgumentCaptor<NotificationSendCommand> captor = ArgumentCaptor.forClass(NotificationSendCommand.class);
        verify(notifications).send(captor.capture());
        NotificationSendCommand command = captor.getValue();
        assertEquals("event-urge", command.requestId());
        assertEquals("PROCESS_TASK_URGED", command.templateCode());
        assertEquals(List.of(41L), command.receiverUserIds());
        assertEquals("请假审批", command.variables().get("title"));
        assertEquals("申请人", command.variables().get("applicantName"));
        assertEquals("2", command.variables().get("urgeCount"));
        assertEquals("PROCESS", command.businessType());
        assertEquals(11L, command.businessId());
        assertEquals("HIGH", command.priority());
    }

    @Test
    void deliversTimeoutEscalationToTheOriginalAssignee() throws Exception {
        ProcessTaskEscalatedEvent event = new ProcessTaskEscalatedEvent("event-timeout", 12L, 23L,
                "LONG_LEAVE", "LEAVE-12", "长期请假", 32L, 42L,
                LocalDateTime.of(2026, 7, 15, 9, 0), LocalDateTime.of(2026, 7, 15, 9, 1));
        ProcessOutboxMessage message = message(event.eventId(), event.taskId(),
                "PROCESS_TASK_ESCALATED", objectMapper.writeValueAsString(event));
        when(notifications.send(org.mockito.ArgumentMatchers.any())).thenReturn(
                new NotificationSendReceipt(event.eventId(), List.of(52L), "ACCEPTED"));

        consumer.consume(message);

        ArgumentCaptor<NotificationSendCommand> captor = ArgumentCaptor.forClass(NotificationSendCommand.class);
        verify(notifications).send(captor.capture());
        NotificationSendCommand command = captor.getValue();
        assertEquals("PROCESS_TASK_ESCALATED", command.templateCode());
        assertEquals(List.of(42L), command.receiverUserIds());
        assertEquals("2026-07-15T09:00", command.variables().get("dueTime"));
        assertEquals("2026-07-15T09:01", command.variables().get("escalatedAt"));
    }

    @Test
    void rejectsEnvelopePayloadIdentityMismatchBeforeCallingNotification() throws Exception {
        ProcessTaskUrgedEvent event = new ProcessTaskUrgedEvent("payload-event", 11L, 22L,
                "SHORT_LEAVE", "LEAVE-11", "请假审批", 31L, "申请人", 41L,
                LocalDateTime.of(2026, 7, 15, 10, 30), 1);
        ProcessOutboxMessage message = message("envelope-event", event.taskId(),
                "PROCESS_TASK_URGED", objectMapper.writeValueAsString(event));

        assertThrows(IllegalArgumentException.class, () -> consumer.consume(message));
        verify(notifications, never()).send(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void requiresNotificationAcceptanceBeforeOutboxCanBeConfirmed() throws Exception {
        ProcessTaskEscalatedEvent event = new ProcessTaskEscalatedEvent("event-timeout", 12L, 23L,
                "LONG_LEAVE", "LEAVE-12", "长期请假", 32L, 42L,
                LocalDateTime.of(2026, 7, 15, 9, 0), LocalDateTime.of(2026, 7, 15, 9, 1));
        ProcessOutboxMessage message = message(event.eventId(), event.taskId(),
                "PROCESS_TASK_ESCALATED", objectMapper.writeValueAsString(event));
        when(notifications.send(org.mockito.ArgumentMatchers.any())).thenReturn(
                new NotificationSendReceipt(event.eventId(), List.of(), "REJECTED"));

        assertThrows(IllegalStateException.class, () -> consumer.consume(message));
    }

    private ProcessOutboxMessage message(String eventId, Long taskId, String eventType, String payload) {
        return new ProcessOutboxMessage(eventId, "PROCESS_TASK", String.valueOf(taskId), eventType, payload, 1);
    }

    private ApplicationContextRunner contextRunner() {
        return new ApplicationContextRunner()
                .withBean(NotificationApplicationService.class, () -> mock(NotificationApplicationService.class))
                .withBean(ObjectMapper.class, ObjectMapper::new)
                .withUserConfiguration(ProcessNotificationOutboxConsumer.class);
    }
}
