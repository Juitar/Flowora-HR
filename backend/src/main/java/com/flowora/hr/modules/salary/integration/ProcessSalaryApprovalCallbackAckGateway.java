package com.flowora.hr.modules.salary.integration;

import com.flowora.hr.modules.process.service.ProcessCallbackEventApplicationService;
import org.springframework.stereotype.Component;

/** Bridges salary callback acknowledgements to the process module's public application service. */
@Component
public class ProcessSalaryApprovalCallbackAckGateway implements SalaryApprovalCallbackAckGateway {
    private final ProcessCallbackEventApplicationService callbacks;

    public ProcessSalaryApprovalCallbackAckGateway(ProcessCallbackEventApplicationService callbacks) {
        this.callbacks = callbacks;
    }

    @Override
    public void ack(String eventId, String consumerName, String status, String errorCode,
                    String errorSummary, String requestId) {
        callbacks.ack(eventId, consumerName, status, errorCode, errorSummary, requestId);
    }
}
