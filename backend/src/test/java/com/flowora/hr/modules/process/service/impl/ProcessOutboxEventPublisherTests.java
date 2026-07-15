package com.flowora.hr.modules.process.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.flowora.hr.modules.process.entity.ProcessOutboxEvent;
import com.flowora.hr.modules.process.event.ProcessTaskEscalatedEvent;
import com.flowora.hr.modules.process.event.ProcessTaskUrgedEvent;
import com.flowora.hr.modules.process.mapper.ProcessOutboxEventMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ProcessOutboxEventPublisherTests {
    @Test
    void persistsSelfContainedPendingUrgeEvent() {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxEventPublisher publisher = new ProcessOutboxEventPublisher(
                mapper, new ObjectMapper().findAndRegisterModules()
                        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
        LocalDateTime urgedAt = LocalDateTime.of(2026, 7, 15, 11, 30);

        publisher.publishTaskUrged(new ProcessTaskUrgedEvent(
                "req-urge-outbox", 1000L, 2000L, "ATTENDANCE_CORRECTION",
                "attendance:1", "补卡申请", 10L, "申请人", 20L, urgedAt, 1));

        ArgumentCaptor<ProcessOutboxEvent> outbox = ArgumentCaptor.forClass(ProcessOutboxEvent.class);
        verify(mapper).insert(outbox.capture());
        assertThat(outbox.getValue().getEventId()).isEqualTo("req-urge-outbox");
        assertThat(outbox.getValue().getAggregateType()).isEqualTo("PROCESS_TASK");
        assertThat(outbox.getValue().getAggregateId()).isEqualTo(2000L);
        assertThat(outbox.getValue().getEventType()).isEqualTo("PROCESS_TASK_URGED");
        assertThat(outbox.getValue().getStatus()).isEqualTo("PENDING");
        assertThat(outbox.getValue().getRetryCount()).isZero();
        assertThat(outbox.getValue().getPayloadJson())
                .contains("\"instanceId\":1000", "\"assigneeUserId\":20", "\"urgeCount\":1");
    }

    @Test
    void persistsSelfContainedPendingEscalationEvent() {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxEventPublisher publisher = new ProcessOutboxEventPublisher(
                mapper, new ObjectMapper().findAndRegisterModules()
                        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
        LocalDateTime dueTime = LocalDateTime.of(2026, 7, 15, 14, 0);
        LocalDateTime escalatedAt = LocalDateTime.of(2026, 7, 15, 14, 30);

        publisher.publishTaskEscalated(new ProcessTaskEscalatedEvent(
                "TIMEOUT_ESCALATE:2000", 1000L, 2000L, "ATTENDANCE_CORRECTION",
                "attendance:1", "补卡申请", 10L, 20L, dueTime, escalatedAt));

        ArgumentCaptor<ProcessOutboxEvent> outbox = ArgumentCaptor.forClass(ProcessOutboxEvent.class);
        verify(mapper).insert(outbox.capture());
        assertThat(outbox.getValue().getEventId()).isEqualTo("TIMEOUT_ESCALATE:2000");
        assertThat(outbox.getValue().getAggregateType()).isEqualTo("PROCESS_TASK");
        assertThat(outbox.getValue().getAggregateId()).isEqualTo(2000L);
        assertThat(outbox.getValue().getEventType()).isEqualTo("PROCESS_TASK_ESCALATED");
        assertThat(outbox.getValue().getStatus()).isEqualTo("PENDING");
        assertThat(outbox.getValue().getRetryCount()).isZero();
        assertThat(outbox.getValue().getPayloadJson())
                .contains("\"instanceId\":1000", "\"assigneeUserId\":20",
                        "\"dueTime\":\"2026-07-15T14:00:00\"",
                        "\"escalatedAt\":\"2026-07-15T14:30:00\"")
                .doesNotContain("businessSummary");
    }
}
