package com.flowora.hr.modules.report.dto;

import java.math.BigDecimal;

public record DepartmentSummaryCandidate(
        Long departmentId,
        String summaryMonth,
        Integer employeeCount,
        Integer newEmployeeCount,
        Integer leaveEmployeeCount,
        BigDecimal attendanceRate,
        Integer lateCount,
        Integer earlyLeaveCount,
        BigDecimal absenceDays,
        BigDecimal overtimeHours,
        BigDecimal salaryCost,
        BigDecimal averageSalary
) {
}
