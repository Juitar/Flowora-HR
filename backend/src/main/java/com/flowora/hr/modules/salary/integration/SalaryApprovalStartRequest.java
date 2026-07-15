package com.flowora.hr.modules.salary.integration;

import java.util.Map;

public record SalaryApprovalStartRequest(
        String processType,
        String businessModule,
        Long businessId,
        String businessCode,
        String title,
        Long applicantId,
        String callbackKey,
        Map<String, Object> variables,
        String requestId,
        Integer submitRound
) {
}
