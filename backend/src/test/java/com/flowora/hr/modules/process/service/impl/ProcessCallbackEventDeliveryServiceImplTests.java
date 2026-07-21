package com.flowora.hr.modules.process.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import com.flowora.hr.modules.process.integration.ProcessCallbackEventDispatcher;
import com.flowora.hr.modules.process.mapper.ProcessCallbackEventMapper;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProcessCallbackEventDeliveryServiceImplTests {
    private static final LocalDateTime DUE_AT = LocalDateTime.of(2026, 7, 16, 10, 0);
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-07-16T10:00:30Z"), ZoneOffset.UTC);

    @Test
    void dispatchesClaimedEventAndCountsSuccessfulAcknowledgement() throws Exception {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackEventDispatcher dispatcher = mock(ProcessCallbackEventDispatcher.class);
        ProcessCallbackEvent event = event(0);
        ProcessCallbackEvent acknowledged = event(0);
        acknowledged.setDeliveryStatus("SUCCESS");
        when(mapper.selectDeliverableIds(DUE_AT, 25)).thenReturn(List.of(1L));
        when(mapper.claim(1L, DUE_AT, DUE_AT.plusSeconds(120))).thenReturn(1);
        when(mapper.selectById(1L)).thenReturn(event, acknowledged);

        int delivered = service(mapper, dispatcher).deliverDueEvents(DUE_AT);

        assertThat(delivered).isEqualTo(1);
        verify(dispatcher).dispatch(event.getPayloadJson());
        verify(mapper, never()).recordDeliveryFailure(any(), any(), anyInt(),
                any(), any(), any(), any());
    }

    @Test
    void schedulesOneMinuteRetryAfterInitialFailure() throws Exception {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackEventDispatcher dispatcher = mock(ProcessCallbackEventDispatcher.class);
        ProcessCallbackEvent event = event(0);
        when(mapper.selectDeliverableIds(DUE_AT, 25)).thenReturn(List.of(1L));
        when(mapper.claim(1L, DUE_AT, DUE_AT.plusSeconds(120))).thenReturn(1);
        when(mapper.selectById(1L)).thenReturn(event);
        doThrow(new IllegalStateException("temporary")).when(dispatcher).dispatch(event.getPayloadJson());

        int delivered = service(mapper, dispatcher).deliverDueEvents(DUE_AT);

        assertThat(delivered).isZero();
        verify(mapper).recordDeliveryFailure(1L, "RETRYING", 1,
                DUE_AT.plusSeconds(30).plusMinutes(1), "IllegalStateException", "审批完成事件投递失败",
                DUE_AT.plusSeconds(30));
    }

    @Test
    void marksDeadAfterThreeScheduledRetriesAreExhausted() throws Exception {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackEventDispatcher dispatcher = mock(ProcessCallbackEventDispatcher.class);
        ProcessCallbackEvent event = event(3);
        when(mapper.selectDeliverableIds(DUE_AT, 25)).thenReturn(List.of(1L));
        when(mapper.claim(1L, DUE_AT, DUE_AT.plusSeconds(120))).thenReturn(1);
        when(mapper.selectById(1L)).thenReturn(event);
        doThrow(new IllegalStateException("still failing")).when(dispatcher).dispatch(event.getPayloadJson());

        service(mapper, dispatcher).deliverDueEvents(DUE_AT);

        verify(mapper).recordDeliveryFailure(1L, "DEAD", 4, null,
                "IllegalStateException", "审批完成事件投递失败", DUE_AT.plusSeconds(30));
    }

    @Test
    void schedulesThirtyMinuteFinalAutomaticRetry() throws Exception {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackEventDispatcher dispatcher = mock(ProcessCallbackEventDispatcher.class);
        ProcessCallbackEvent event = event(2);
        when(mapper.selectDeliverableIds(DUE_AT, 25)).thenReturn(List.of(1L));
        when(mapper.claim(1L, DUE_AT, DUE_AT.plusSeconds(120))).thenReturn(1);
        when(mapper.selectById(1L)).thenReturn(event);
        doThrow(new IllegalStateException("temporary")).when(dispatcher).dispatch(event.getPayloadJson());

        service(mapper, dispatcher).deliverDueEvents(DUE_AT);

        verify(mapper).recordDeliveryFailure(1L, "RETRYING", 3,
                DUE_AT.plusSeconds(30).plusMinutes(30), "IllegalStateException", "审批完成事件投递失败",
                DUE_AT.plusSeconds(30));
    }

    @Test
    void rejectsChangedPayloadBeforeCallingConsumer() throws Exception {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackEventDispatcher dispatcher = mock(ProcessCallbackEventDispatcher.class);
        ProcessCallbackEvent event = event(0);
        event.setPayloadHash("changed");
        when(mapper.selectDeliverableIds(DUE_AT, 25)).thenReturn(List.of(1L));
        when(mapper.claim(1L, DUE_AT, DUE_AT.plusSeconds(120))).thenReturn(1);
        when(mapper.selectById(1L)).thenReturn(event);

        service(mapper, dispatcher).deliverDueEvents(DUE_AT);

        verify(dispatcher, never()).dispatch(any());
        verify(mapper).recordDeliveryFailure(eq(1L), eq("RETRYING"), eq(1), any(),
                eq("IllegalStateException"), eq("审批完成事件投递失败"), any());
    }

    private ProcessCallbackEventDeliveryServiceImpl service(ProcessCallbackEventMapper mapper,
                                                             ProcessCallbackEventDispatcher dispatcher) {
        return new ProcessCallbackEventDeliveryServiceImpl(mapper, dispatcher,
                new ProcessCallbackPayloadIntegrity(new ObjectMapper()), 25, 120, CLOCK);
    }

    private ProcessCallbackEvent event(int retryCount) throws Exception {
        ProcessCallbackEvent event = new ProcessCallbackEvent();
        event.setId(1L);
        event.setEventId("event-1");
        event.setPayloadJson("{\"eventId\":\"event-1\"}");
        event.setPayloadHash(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(event.getPayloadJson().getBytes(StandardCharsets.UTF_8))));
        event.setDeliveryStatus("RETRYING");
        event.setRetryCount(retryCount);
        return event;
    }
}
