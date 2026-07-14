package com.flowora.hr.modules.report.dto;

import java.time.LocalDateTime;

public record ReportDataQualityIssueView(Long id, String summaryMonth, String dataDomain,
                                         String sourceType, Long sourceId, Long departmentId,
                                         String ruleCode, String severity, String message,
                                         String status, String ignoreReason,
                                         LocalDateTime detectedTime, LocalDateTime resolvedTime) {
}
