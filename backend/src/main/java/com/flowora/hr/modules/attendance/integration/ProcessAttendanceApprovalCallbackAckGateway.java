package com.flowora.hr.modules.attendance.integration;

import com.flowora.hr.modules.process.service.ProcessCallbackEventApplicationService;
import org.springframework.stereotype.Component;

/** Bridges attendance callback acknowledgements to the process module's public application service. */
@Component
public class ProcessAttendanceApprovalCallbackAckGateway implements AttendanceApprovalCallbackAckGateway {
    private final ProcessCallbackEventApplicationService callbacks;

    public ProcessAttendanceApprovalCallbackAckGateway(ProcessCallbackEventApplicationService callbacks) {
        this.callbacks = callbacks;
    }

    @Override
    public void ack(String eventId, String consumerName, String status, String errorCode,
                    String errorSummary, String requestId) {
        callbacks.ack(eventId, consumerName, status, errorCode, errorSummary, requestId);
    }
}
