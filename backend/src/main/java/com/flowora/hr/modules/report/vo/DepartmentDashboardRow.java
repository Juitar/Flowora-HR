package com.flowora.hr.modules.report.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;

public record DepartmentDashboardRow(@JsonSerialize(using = ToStringSerializer.class) Long departmentId,
                                     String month, Integer employeeCount,
                                     BigDecimal attendanceRate, Integer lateCount,
                                     Integer leaveRequestEmployeeCount, Integer earlyLeaveCount, BigDecimal absenceDays,
                                     BigDecimal overtimeHours, BigDecimal salaryCost,
                                     BigDecimal averageSalary, String costCaliber, String qualityStatus) {
}
