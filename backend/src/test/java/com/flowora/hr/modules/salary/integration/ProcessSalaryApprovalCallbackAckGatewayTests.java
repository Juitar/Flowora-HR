package com.flowora.hr.modules.salary.integration;

import com.flowora.hr.modules.process.service.ProcessCallbackEventApplicationService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ProcessSalaryApprovalCallbackAckGatewayTests {
    @Test
    void delegatesAcknowledgementToPublicProcessApplicationService() {
        ProcessCallbackEventApplicationService callbacks = mock(ProcessCallbackEventApplicationService.class);
        new ProcessSalaryApprovalCallbackAckGateway(callbacks).ack(
                "event-1", "flowora-salary", "CONSUMED", null, null, "request-1");

        verify(callbacks).ack("event-1", "flowora-salary", "CONSUMED", null, null, "request-1");
    }
}
