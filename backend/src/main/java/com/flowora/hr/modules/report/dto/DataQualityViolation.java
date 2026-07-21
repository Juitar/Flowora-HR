package com.flowora.hr.modules.report.dto;

public record DataQualityViolation(
        String dataDomain,
        String sourceType,
        Long sourceId,
        Long departmentId,
        String ruleCode,
        String severity,
        String message
) {
}
