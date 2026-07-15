package com.flowora.hr.modules.report.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDateTime;

public record ReportDataQualityIssueView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                         String summaryMonth, String dataDomain,
                                         String sourceType,
                                         @JsonSerialize(using = ToStringSerializer.class) Long sourceId,
                                         @JsonSerialize(using = ToStringSerializer.class) Long departmentId,
                                         String ruleCode, String severity, String message,
                                         String status, String ignoreReason,
                                         LocalDateTime detectedTime, LocalDateTime resolvedTime) {
}
