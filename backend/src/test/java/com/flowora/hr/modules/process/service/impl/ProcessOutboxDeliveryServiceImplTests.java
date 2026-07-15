package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.modules.process.entity.ProcessOutboxEvent;
import com.flowora.hr.modules.process.event.ProcessOutboxMessage;
import com.flowora.hr.modules.process.mapper.ProcessOutboxEventMapper;
import com.flowora.hr.modules.process.port.ProcessOutboxConsumer;
import com.flowora.hr.modules.process.service.ProcessOutboxConsumerRegistry;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProcessOutboxDeliveryServiceImplTests {
    private static final LocalDateTime DUE_AT = LocalDateTime.of(2026, 7, 15, 15, 30);
    private static final LocalDateTime COMPLETED_AT = LocalDateTime.of(2026, 7, 15, 15, 31);
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-07-15T07:31:00Z"), ZoneId.of("Asia/Shanghai"));

    @Test
    void marksTheProductionConstructorForSpringInjection() {
        var injectableConstructors = List.of(ProcessOutboxDeliveryServiceImpl.class.getDeclaredConstructors())
                .stream()
                .filter(constructor -> constructor.isAnnotationPresent(Autowired.class))
                .toList();

        assertThat(injectableConstructors).hasSize(1);
        assertThat(injectableConstructors.getFirst().getParameterCount()).isEqualTo(7);
    }

    @Test
    void leavesPendingEventsUntouchedWhenNoAdapterIsRegistered() {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxConsumerRegistry registry = new ProcessOutboxConsumerRegistry(List.of());
        ProcessOutboxDeliveryServiceImpl service = service(mapper, registry, 3);

        assertThat(service.deliverDueEvents(DUE_AT)).isZero();

        verifyNoInteractions(mapper);
    }

    @Test
    void claimsAndAcknowledgesAConsumedEvent() throws Exception {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxConsumer consumer = consumer();
        ProcessOutboxConsumerRegistry registry = new ProcessOutboxConsumerRegistry(List.of(consumer));
        ProcessOutboxDeliveryServiceImpl service = service(mapper, registry, 3);
        ProcessOutboxEvent event = event(0);
        arrangeClaim(mapper, event, true);
        when(mapper.acknowledge(eq(1L), anyString(), any(LocalDateTime.class))).thenReturn(1);

        assertThat(service.deliverDueEvents(DUE_AT)).isEqualTo(1);

        ArgumentCaptor<ProcessOutboxMessage> message = ArgumentCaptor.forClass(ProcessOutboxMessage.class);
        verify(consumer).consume(message.capture());
        assertThat(message.getValue().eventId()).isEqualTo("event-1");
        assertThat(message.getValue().aggregateId()).isEqualTo("20");
        assertThat(message.getValue().payloadJson()).isEqualTo("{\"safe\":true}");
        assertThat(message.getValue().attempt()).isEqualTo(1);
        verify(mapper).acknowledge(eq(1L), anyString(), eq(COMPLETED_AT));
        verify(mapper, never()).recordFailure(any(), anyString(), anyString(),
                any(Integer.class), any(), anyString(), any());
    }

    @Test
    void schedulesExponentialRetryWithoutPersistingExceptionDetails() throws Exception {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxConsumer consumer = consumer();
        doThrow(new IOException("secret remote response")).when(consumer).consume(any());
        ProcessOutboxDeliveryServiceImpl service = service(mapper,
                new ProcessOutboxConsumerRegistry(List.of(consumer)), 3);
        ProcessOutboxEvent event = event(1);
        arrangeClaim(mapper, event, true);

        assertThat(service.deliverDueEvents(DUE_AT)).isZero();

        verify(mapper).recordFailure(eq(1L), anyString(), eq("FAILED"), eq(2),
                eq(COMPLETED_AT.plusSeconds(60)), eq("IOException"), eq(COMPLETED_AT));
        verify(mapper, never()).acknowledge(any(), anyString(), any());
    }

    @Test
    void movesEventToDeadAfterConfiguredMaximumAttempts() throws Exception {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxConsumer consumer = consumer();
        doThrow(new IllegalStateException("failed")).when(consumer).consume(any());
        ProcessOutboxDeliveryServiceImpl service = service(mapper,
                new ProcessOutboxConsumerRegistry(List.of(consumer)), 3);
        ProcessOutboxEvent event = event(2);
        arrangeClaim(mapper, event, true);

        assertThat(service.deliverDueEvents(DUE_AT)).isZero();

        verify(mapper).recordFailure(eq(1L), anyString(), eq("DEAD"), eq(3), isNull(),
                eq("IllegalStateException"), any(LocalDateTime.class));
    }

    @Test
    void onlyTheAtomicLeaseWinnerInvokesConsumer() throws Exception {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxConsumer consumer = consumer();
        ProcessOutboxDeliveryServiceImpl service = service(mapper,
                new ProcessOutboxConsumerRegistry(List.of(consumer)), 3);
        ProcessOutboxEvent event = event(0);
        arrangeClaim(mapper, event, false);

        assertThat(service.deliverDueEvents(DUE_AT)).isZero();

        verify(consumer, never()).consume(any());
        verify(mapper, never()).acknowledge(any(), anyString(), any());
    }

    @Test
    void continuesBatchWhenOneEventHasAnInfrastructureFailure() throws Exception {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxConsumer consumer = consumer();
        ProcessOutboxDeliveryServiceImpl service = service(mapper,
                new ProcessOutboxConsumerRegistry(List.of(consumer)), 3);
        ProcessOutboxEvent second = event(0);
        second.setId(2L);
        second.setEventId("event-2");
        when(mapper.selectDeliverableIds(anyList(), eq(DUE_AT), eq(10))).thenReturn(List.of(1L, 2L));
        when(mapper.selectById(1L)).thenThrow(new IllegalStateException("database read failed"));
        when(mapper.selectById(2L)).thenReturn(second);
        when(mapper.claim(eq(2L), anyString(), eq(DUE_AT), eq(DUE_AT.plusSeconds(60))))
                .thenAnswer(invocation -> {
                    second.setStatus("PROCESSING");
                    second.setLockToken(invocation.getArgument(1));
                    return 1;
                });
        when(mapper.acknowledge(eq(2L), anyString(), eq(COMPLETED_AT))).thenReturn(1);

        assertThat(service.deliverDueEvents(DUE_AT)).isEqualTo(1);

        verify(consumer).consume(any());
        verify(mapper).acknowledge(eq(2L), anyString(), eq(COMPLETED_AT));
    }

    private void arrangeClaim(ProcessOutboxEventMapper mapper, ProcessOutboxEvent event, boolean won) {
        when(mapper.selectDeliverableIds(anyList(), eq(DUE_AT), eq(10))).thenReturn(List.of(1L));
        when(mapper.selectById(1L)).thenReturn(event);
        when(mapper.claim(eq(1L), anyString(), eq(DUE_AT), eq(DUE_AT.plusSeconds(60))))
                .thenAnswer(invocation -> {
                    if (!won) return 0;
                    event.setStatus("PROCESSING");
                    event.setLockToken(invocation.getArgument(1));
                    return 1;
                });
    }

    private ProcessOutboxDeliveryServiceImpl service(ProcessOutboxEventMapper mapper,
                                                      ProcessOutboxConsumerRegistry registry,
                                                      int maxAttempts) {
        return new ProcessOutboxDeliveryServiceImpl(mapper, registry,
                10, maxAttempts, 30, 120, 60, CLOCK);
    }

    private ProcessOutboxConsumer consumer() {
        ProcessOutboxConsumer consumer = mock(ProcessOutboxConsumer.class);
        when(consumer.supportedEventTypes()).thenReturn(Set.of("PROCESS_TASK_URGED"));
        return consumer;
    }

    private ProcessOutboxEvent event(int retryCount) {
        ProcessOutboxEvent event = new ProcessOutboxEvent();
        event.setId(1L);
        event.setEventId("event-1");
        event.setAggregateType("PROCESS_TASK");
        event.setAggregateId(20L);
        event.setEventType("PROCESS_TASK_URGED");
        event.setPayloadJson("{\"safe\":true}");
        event.setStatus("PENDING");
        event.setRetryCount(retryCount);
        return event;
    }
}
