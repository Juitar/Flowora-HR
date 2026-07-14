package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.DataQualityViolation;

import java.time.LocalDateTime;
import java.util.List;

public interface ReportDataQualityIssueService {
    void synchronizeSource(String summaryMonth, String dataDomain, String sourceType,
                           Long sourceId, List<DataQualityViolation> currentViolations,
                           LocalDateTime detectedTime, Long operatorId);

    void ignore(Long issueId, String reason, Long resolverId, LocalDateTime resolvedTime);
}
