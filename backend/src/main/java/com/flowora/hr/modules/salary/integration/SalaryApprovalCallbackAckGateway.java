package com.flowora.hr.modules.salary.integration;

public interface SalaryApprovalCallbackAckGateway {
    void ack(String eventId, String consumerName, String status, String errorCode,
             String errorSummary, String requestId);
}
