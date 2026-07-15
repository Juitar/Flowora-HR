package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import com.flowora.hr.modules.process.mapper.ProcessCallbackEventMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
        event.setConsumerName("flowora-salary");
        event.setConsumerStatus("CONSUMED");
        event.setAckRequestId("ack-1");
        when(mapper.selectOne(any())).thenReturn(event);

        new ProcessCallbackEventApplicationServiceImpl(mapper).ack(
                "approval-1", "flowora-salary", "CONSUMED", null, null, "ack-1");

        verify(mapper, never()).updateById(any(ProcessCallbackEvent.class));
    }

    @Test
    void recoversRetryableFailureWithANewSuccessfulAck() {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackEvent event = new ProcessCallbackEvent();
        event.setEventId("approval-1");
        event.setConsumerName("flowora-salary");
        event.setConsumerStatus("RETRYABLE_FAILED");
        event.setAckRequestId("ack-failed");
        event.setLastErrorCode("TEMPORARY");
        event.setLastError("暂时失败");
        when(mapper.selectOne(any())).thenReturn(event);
        when(mapper.updateById(event)).thenReturn(1);

        new ProcessCallbackEventApplicationServiceImpl(mapper).ack(
                "approval-1", "flowora-salary", "CONSUMED", null, null, "ack-recovered");

        assertThat(event.getDeliveryStatus()).isEqualTo("SUCCESS");
        assertThat(event.getConsumerStatus()).isEqualTo("CONSUMED");
        assertThat(event.getAckRequestId()).isEqualTo("ack-recovered");
        assertThat(event.getLastErrorCode()).isNull();
        assertThat(event.getLastError()).isNull();
    }

    @Test
    void rejectsRecoveryFromAnotherConsumer() {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackEvent event = new ProcessCallbackEvent();
        event.setEventId("approval-1");
        event.setConsumerName("flowora-salary");
        event.setConsumerStatus("RETRYABLE_FAILED");
        event.setAckRequestId("ack-failed");
        when(mapper.selectOne(any())).thenReturn(event);

        assertThatThrownBy(() -> new ProcessCallbackEventApplicationServiceImpl(mapper).ack(
                "approval-1", "flowora-attendance", "CONSUMED", null, null, "ack-recovered"))
                .isInstanceOf(com.flowora.hr.common.exception.BusinessException.class);

        verify(mapper, never()).updateById(any(ProcessCallbackEvent.class));
    }
}
