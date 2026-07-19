package com.flowora.hr.modules.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.ai.entity.AiCallLog;
import com.flowora.hr.modules.ai.entity.AiMessage;
import com.flowora.hr.modules.ai.mapper.AiCallLogMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AiCallLogServiceTests {
    @Test
    void recordsOnlyRedactedSummaryAndLowCardinalityFields() {
        AiCallLogMapper mapper = mock(AiCallLogMapper.class);
        AiCallLogService service = new AiCallLogService(mapper, new ObjectMapper());
        AiMessage message = new AiMessage();
        message.setId(3L); message.setSessionId(2L); message.setUserId(1L); message.setRequestId("request-1");
        message.setContentSummary("salary=1000 token=secret useful summary"); message.setWarnings("[\"FALLBACK_USED\"]");

        service.record(message, "/attendance", "attendance.mySummary", "PARTIAL_SUCCESS", "AI_GATEWAY_ERROR", "ALLOWED", 120);

        ArgumentCaptor<AiCallLog> captor = ArgumentCaptor.forClass(AiCallLog.class);
        verify(mapper).insert(captor.capture());
        assertFalse(captor.getValue().getResultSummary().contains("1000"));
        assertFalse(captor.getValue().getResultSummary().contains("secret"));
        assertTrue(captor.getValue().getResultSummary().contains("AI_GATEWAY_ERROR"));
    }
}
