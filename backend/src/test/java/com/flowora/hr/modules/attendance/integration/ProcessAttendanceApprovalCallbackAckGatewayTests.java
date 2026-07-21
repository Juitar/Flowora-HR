package com.flowora.hr.modules.attendance.integration;

import com.flowora.hr.modules.process.service.ProcessCallbackEventApplicationService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ProcessAttendanceApprovalCallbackAckGatewayTests {
    @Test
    void delegatesAcknowledgementToPublicProcessApplicationService() {
        ProcessCallbackEventApplicationService callbacks = mock(ProcessCallbackEventApplicationService.class);
        new ProcessAttendanceApprovalCallbackAckGateway(callbacks).ack(
                "event-1", "flowora-attendance", "CONSUMED", null, null, "request-1");

        verify(callbacks).ack("event-1", "flowora-attendance", "CONSUMED", null, null, "request-1");
    }
}
