package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import com.flowora.hr.modules.process.mapper.ProcessCallbackEventMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProcessCallbackEventApplicationServiceImplTests {
    @Test
    void recordsConsumedAckWithoutChangingPayload() {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackEvent event = new ProcessCallbackEvent();
        event.setEventId("approval-1");
        event.setPayloadJson("{\"eventId\":\"approval-1\"}");
        when(mapper.selectOne(any())).thenReturn(event);
        when(mapper.updateById(event)).thenReturn(1);

        new ProcessCallbackEventApplicationServiceImpl(mapper).ack(
                "approval-1", "flowora-salary", "CONSUMED", null, null, "ack-1");

        assertThat(event.getDeliveryStatus()).isEqualTo("SUCCESS");
        assertThat(event.getConsumerStatus()).isEqualTo("CONSUMED");
        assertThat(event.getAckRequestId()).isEqualTo("ack-1");
        assertThat(event.getPayloadJson()).isEqualTo("{\"eventId\":\"approval-1\"}");
    }

    @Test
    void replaysSameAckRequestWithoutSecondUpdate() {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackEvent event = new ProcessCallbackEvent();
        event.setEventId("approval-1");
        event.setAckRequestId("ack-1");
        when(mapper.selectOne(any())).thenReturn(event);

        new ProcessCallbackEventApplicationServiceImpl(mapper).ack(
                "approval-1", "flowora-salary", "CONSUMED", null, null, "ack-1");

        verify(mapper, never()).updateById(any(ProcessCallbackEvent.class));
    }
}
