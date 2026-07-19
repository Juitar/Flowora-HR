package com.flowora.hr.modules.process.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import com.flowora.hr.modules.process.entity.ProcessCallbackRetryAudit;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import com.flowora.hr.modules.process.mapper.ProcessCallbackEventMapper;
import com.flowora.hr.modules.process.mapper.ProcessCallbackRetryAuditMapper;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;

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

        service(mapper).ack(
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

        service(mapper).ack(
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

        service(mapper).ack(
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

        assertThatThrownBy(() -> service(mapper).ack(
                "approval-1", "flowora-attendance", "CONSUMED", null, null, "ack-recovered"))
                .isInstanceOf(com.flowora.hr.common.exception.BusinessException.class);

        verify(mapper, never()).updateById(any(ProcessCallbackEvent.class));
    }

    @Test
    void manuallyRetriesDeadEventWithoutChangingPayload() throws Exception {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackRetryAuditMapper auditMapper = mock(ProcessCallbackRetryAuditMapper.class);
        ProcessCallbackEvent event = retryableEvent("DEAD", null);
        when(mapper.selectOne(any())).thenReturn(event);
        when(auditMapper.insert(any(ProcessCallbackRetryAudit.class))).thenReturn(1);
        when(mapper.resetForManualRetry(eq(event.getId()), any())).thenReturn(1);

        new ProcessCallbackEventApplicationServiceImpl(mapper, auditMapper, integrity())
                .retry("approval-1", "manual-retry-1", " 运维确认业务依赖已恢复 ");

        verify(mapper).resetForManualRetry(eq(1L), any());
        verify(auditMapper).insert(argThat((ProcessCallbackRetryAudit audit) -> "approval-1".equals(audit.getEventId())
                && "manual-retry-1".equals(audit.getRequestId())
                && "DEAD".equals(audit.getRetryFromStatus())
                && "运维确认业务依赖已恢复".equals(audit.getReason())));
        assertThat(event.getPayloadJson()).isEqualTo("{\"eventId\":\"approval-1\"}");
    }

    @Test
    void repairsTrustedLegacyHashDuringManualRetry() throws Exception {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackRetryAuditMapper auditMapper = mock(ProcessCallbackRetryAuditMapper.class);
        ProcessCallbackEvent event = trustedLegacyEvent();
        String oldHash = event.getPayloadHash();
        ProcessCallbackPayloadIntegrity integrity = integrity();
        String repairedHash = integrity.hash(event.getPayloadJson());
        when(mapper.selectOne(any())).thenReturn(event);
        when(mapper.repairPayloadHashForManualRetry(
                eq(1L), eq(oldHash), eq(repairedHash), any())).thenReturn(1);
        when(auditMapper.insert(any(ProcessCallbackRetryAudit.class))).thenReturn(1);
        when(mapper.resetForManualRetry(eq(1L), any())).thenReturn(1);

        new ProcessCallbackEventApplicationServiceImpl(mapper, auditMapper, integrity)
                .retry("approval-1", "manual-retry-legacy", "修复历史载荷哈希后重投");

        assertThat(event.getPayloadHash()).isEqualTo(repairedHash);
        verify(mapper).repairPayloadHashForManualRetry(
                eq(1L), eq(oldHash), eq(repairedHash), any());
        verify(mapper).resetForManualRetry(eq(1L), any());
    }

    @Test
    void rejectsManualRetryForConsumedEvent() throws Exception {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackRetryAuditMapper auditMapper = mock(ProcessCallbackRetryAuditMapper.class);
        ProcessCallbackEvent event = retryableEvent("SUCCESS", "CONSUMED");
        when(mapper.selectOne(any())).thenReturn(event);

        assertThatThrownBy(() -> new ProcessCallbackEventApplicationServiceImpl(mapper, auditMapper, integrity())
                .retry("approval-1", "manual-retry-1", "不应重投"))
                .isInstanceOf(com.flowora.hr.common.exception.BusinessException.class);

        verify(auditMapper, never()).insert(any(ProcessCallbackRetryAudit.class));
        verify(mapper, never()).resetForManualRetry(any(), any());
    }

    @Test
    void replaysSameManualRetryRequestWithoutResettingAgain() {
        ProcessCallbackEventMapper mapper = mock(ProcessCallbackEventMapper.class);
        ProcessCallbackRetryAuditMapper auditMapper = mock(ProcessCallbackRetryAuditMapper.class);
        ProcessCallbackRetryAudit replay = new ProcessCallbackRetryAudit();
        replay.setEventId("approval-1");
        replay.setRequestId("manual-retry-1");
        replay.setReason("依赖已恢复");
        when(auditMapper.selectOne(any())).thenReturn(replay);

        new ProcessCallbackEventApplicationServiceImpl(mapper, auditMapper, integrity())
                .retry("approval-1", "manual-retry-1", "依赖已恢复");

        verify(mapper, never()).selectOne(any());
        verify(mapper, never()).resetForManualRetry(any(), any());
    }

    private ProcessCallbackEventApplicationServiceImpl service(ProcessCallbackEventMapper mapper) {
        return new ProcessCallbackEventApplicationServiceImpl(
                mapper, mock(ProcessCallbackRetryAuditMapper.class), integrity());
    }

    private ProcessCallbackPayloadIntegrity integrity() {
        return new ProcessCallbackPayloadIntegrity(new ObjectMapper().findAndRegisterModules());
    }

    private ProcessCallbackEvent retryableEvent(String deliveryStatus, String consumerStatus) throws Exception {
        String payload = "{\"eventId\":\"approval-1\"}";
        ProcessCallbackEvent event = new ProcessCallbackEvent();
        event.setId(1L);
        event.setEventId("approval-1");
        event.setDeliveryStatus(deliveryStatus);
        event.setConsumerStatus(consumerStatus);
        event.setPayloadJson(payload);
        event.setPayloadHash(HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(payload.getBytes(StandardCharsets.UTF_8))));
        return event;
    }

    private ProcessCallbackEvent trustedLegacyEvent() throws Exception {
        ProcessCallbackPayloadIntegrity integrity = integrity();
        ProcessCallbackCompletedEvent payload = new ProcessCallbackCompletedEvent(
                "approval-1", 1, "approval-center", 100L,
                "SALARY_BATCH_APPROVAL", "SALARY", 200L, "SAL-1",
                "APPROVED", "salaryBatchCallback", null,
                LocalDateTime.of(2026, 7, 19, 12, 0));
        ProcessCallbackEvent event = new ProcessCallbackEvent();
        event.setId(1L);
        event.setEventId("approval-1");
        event.setInstanceId(100L);
        event.setBusinessModule("SALARY");
        event.setBusinessId(200L);
        event.setResult("APPROVED");
        event.setCallbackKey("salaryBatchCallback");
        event.setDeliveryStatus("DEAD");
        event.setPayloadJson("""
                {"result":"APPROVED","eventId":"approval-1","schemaVersion":1,
                 "producer":"approval-center","processInstanceId":100,
                 "processType":"SALARY_BATCH_APPROVAL","businessModule":"SALARY",
                 "businessId":200,"businessCode":"SAL-1",
                 "callbackKey":"salaryBatchCallback","reason":null,
                 "occurredAt":"2026-07-19T12:00:00"}
                """);
        event.setPayloadHash(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(integrity.serialize(payload).getBytes(StandardCharsets.UTF_8))));
        return event;
    }
}
