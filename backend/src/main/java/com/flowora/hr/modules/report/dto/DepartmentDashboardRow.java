package com.flowora.hr.modules.report.dto;

import java.math.BigDecimal;

public record DepartmentDashboardRow(Long departmentId, String month, Integer employeeCount,
                                     BigDecimal attendanceRate, Integer lateCount,
                                     Integer earlyLeaveCount, BigDecimal absenceDays,
                                     BigDecimal overtimeHours, BigDecimal salaryCost,
                                     BigDecimal averageSalary, String qualityStatus) {
}
