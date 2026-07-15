package com.flowora.hr.modules.report.dto;

import java.math.BigDecimal;

public record AttendanceQualitySource(
        Long sourceId,
        Long employeeId,
        Long departmentId,
        String summaryMonth,
        String status,
        BigDecimal workDays,
        BigDecimal actualWorkDays,
        Integer lateCount,
        Integer earlyLeaveCount,
        BigDecimal absenceDays,
        BigDecimal overtimeHours
) {
}
