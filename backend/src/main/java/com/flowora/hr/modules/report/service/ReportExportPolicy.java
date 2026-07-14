package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Set;

@Component
public class ReportExportPolicy {
    public static final int ASYNC_ROW_THRESHOLD = 5_000;
    public static final int RETENTION_DAYS = 7;
    public static final String DATA_QUALITY_BLOCKED = "DATA_QUALITY_BLOCKED";

    private static final Set<String> REPORT_TYPES = Set.of(
            "ATTENDANCE_MONTHLY",
            "SALARY_DETAIL",
            "SALARY_BANK_PAYMENT",
            "HR_OVERVIEW",
            "COST_ANALYSIS"
    );

    public void validateReportType(String reportType) {
        if (!REPORT_TYPES.contains(reportType)) {
            throw new BusinessException(2_12_002, "报表导出类型不合法");
        }
    }

    public boolean mustRunAsynchronously(long rowCount) {
        return rowCount > ASYNC_ROW_THRESHOLD;
    }

    public LocalDateTime expireAt(LocalDateTime successTime) {
        if (successTime == null) {
            throw new IllegalArgumentException("successTime must not be null");
        }
        return successTime.plusDays(RETENTION_DAYS);
    }
}
