package com.flowora.hr.modules.report.dto;

import java.time.LocalDateTime;

public record ReportQualityResponse<T>(
        T data,
        String dataQualityStatus,
        LocalDateTime dataAsOf,
        int qualityIssueCount,
        boolean fallbackUsed,
        String qualityMessage
) {
}
