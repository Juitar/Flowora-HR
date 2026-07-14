package com.flowora.hr.modules.report.integration;

import java.util.Map;

public interface ReportNotificationGateway {
    void send(String templateCode, Long recipientUserId, Map<String, Object> variables, String requestId);
}
