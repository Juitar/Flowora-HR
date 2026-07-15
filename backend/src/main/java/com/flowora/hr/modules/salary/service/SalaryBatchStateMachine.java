package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
public class SalaryBatchStateMachine {
    private static final Map<String, Map<String, String>> TRANSITIONS = Map.ofEntries(
            Map.entry("DRAFT", Map.of("START_CALCULATION", "CALCULATING", "CANCEL", "CANCELED")),
            Map.entry("CALCULATING", Map.of(
                    "CALCULATION_SUCCESS", "CALCULATED",
                    "TECHNICAL_FAILURE", "RETRYING",
                    "BUSINESS_FAILURE", "FAILED")),
            Map.entry("RETRYING", Map.of("RETRY_DUE", "CALCULATING", "RETRY_EXHAUSTED", "BLOCKED")),
            Map.entry("FAILED", Map.of("MANUAL_RECOVER", "CALCULATING", "CANCEL", "CANCELED")),
            Map.entry("BLOCKED", Map.of("MANUAL_RECOVER", "CALCULATING", "CANCEL", "CANCELED")),
            Map.entry("CALCULATED", Map.of("SUBMIT", "APPROVING", "ADJUST", "DRAFT", "CANCEL", "CANCELED")),
            Map.entry("APPROVING", Map.of("APPROVE", "APPROVED", "REJECT", "REJECTED")),
            Map.entry("REJECTED", Map.of("MANUAL_RECOVER", "CALCULATING", "ADJUST", "DRAFT", "CANCEL", "CANCELED")),
            Map.entry("APPROVED", Map.of("PUBLISH", "PUBLISHED")),
            Map.entry("PUBLISHED", Map.of("MARK_PAID", "PAID")),
            Map.entry("PAID", Map.of("ARCHIVE", "LOCKED")),
            Map.entry("LOCKED", Map.of()),
            Map.entry("CANCELED", Map.of()));

    private static final Set<String> TERMINAL_APPROVAL_RESULTS = Set.of("REJECTED", "CANCELLED", "TERMINATED");

    public String transition(String currentStatus, String event) {
        String target = TRANSITIONS.getOrDefault(currentStatus, Map.of()).get(event);
        if (target == null) {
            throw new BusinessException(2_08_001, "薪资批次状态不允许当前操作");
        }
        return target;
    }

    public String approvalEvent(String approvalResult) {
        if ("APPROVED".equals(approvalResult)) return "APPROVE";
        if (TERMINAL_APPROVAL_RESULTS.contains(approvalResult)) return "REJECT";
        throw new BusinessException(2_08_001, "审批结果不合法");
    }
}
