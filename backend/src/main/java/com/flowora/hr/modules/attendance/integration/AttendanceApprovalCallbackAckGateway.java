package com.flowora.hr.modules.attendance.integration;

public interface AttendanceApprovalCallbackAckGateway {
    void ack(String eventId, String consumerName, String status, String errorCode,
             String errorSummary, String requestId);
}
