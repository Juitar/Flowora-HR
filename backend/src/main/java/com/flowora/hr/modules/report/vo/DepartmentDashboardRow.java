package com.flowora.hr.modules.report.vo;

import java.math.BigDecimal;

public record DepartmentDashboardRow(Long departmentId, String month, Integer employeeCount,
                                     BigDecimal attendanceRate, Integer lateCount,
                                     Integer leaveRequestEmployeeCount, Integer earlyLeaveCount, BigDecimal absenceDays,
                                     BigDecimal overtimeHours, BigDecimal salaryCost,
                                     BigDecimal averageSalary, String costCaliber, String qualityStatus) {
}
