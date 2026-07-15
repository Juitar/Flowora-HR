package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Set;

@Component
public class ReportExportPolicy {
    public static final int ASYNC_ROW_THRESHOLD = 5_000;
    public static final int RETENTION_DAYS = 7;
    public static final String DATA_QUALITY_BLOCKED = "DATA_QUALITY_BLOCKED";
    public static final String AUTHORIZATION_EXPIRED = "EXPORT_AUTHORIZATION_EXPIRED";

    private static final Set<String> REPORT_TYPES = Set.of(
            "ATTENDANCE_MONTHLY",
            "SALARY_DETAIL",
            "SALARY_BANK_PAYMENT",
            "HR_OVERVIEW",
            "COST_ANALYSIS"
    );
    private static final Map<String, Set<String>> QUERY_KEYS = Map.of(
            "ATTENDANCE_MONTHLY", Set.of("month", "summaryMonth", "employeeIds", "departmentIds"),
            "SALARY_DETAIL", Set.of("month", "salaryMonth", "caliber", "employeeIds", "departmentIds"),
            "SALARY_BANK_PAYMENT", Set.of("month", "salaryMonth", "paymentDate", "employeeIds", "departmentIds"),
            "HR_OVERVIEW", Set.of("month", "employeeIds", "departmentIds"),
            "COST_ANALYSIS", Set.of("month", "salaryMonth", "caliber", "employeeIds", "departmentIds")
    );

    public void validateReportType(String reportType) {
        if (!REPORT_TYPES.contains(reportType)) {
            throw new BusinessException(2_12_002, "报表导出类型不合法");
        }
    }

    public void validateQueryParams(String reportType, Map<String, Object> queryParams) {
        if (queryParams == null) {
            throw new BusinessException(2_12_002, "报表导出查询参数不完整");
        }
        Set<String> allowed = QUERY_KEYS.get(reportType);
        if (allowed == null || !allowed.containsAll(queryParams.keySet())) {
            throw new BusinessException(2_12_002, "报表导出查询参数包含未允许字段");
        }
        if (!"SALARY_BANK_PAYMENT".equals(reportType)) return;
        Object paymentDate = queryParams.get("paymentDate");
        try {
            LocalDate.parse(String.valueOf(paymentDate));
        } catch (DateTimeParseException | NullPointerException exception) {
            throw new BusinessException(2_12_002, "银行代发导出必须提供合法的 paymentDate");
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
