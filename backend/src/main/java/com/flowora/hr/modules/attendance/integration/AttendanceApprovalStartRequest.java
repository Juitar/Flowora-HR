package com.flowora.hr.modules.attendance.integration;

import java.util.Map;

public record AttendanceApprovalStartRequest(String processType, String businessModule, Long businessId,
                                             String businessCode, String title, Long applicantId,
                                             String callbackKey, Map<String, Object> variables,
                                             String requestId, Integer submitRound) {
}
