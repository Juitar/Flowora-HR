package com.flowora.hr.modules.process.service;

public interface ProcessCallbackEventApplicationService {
    void ack(String eventId, String consumerName, String status, String errorCode,
             String errorSummary, String requestId);

    void retry(String eventId, String requestId, String reason);
}
