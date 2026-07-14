package com.flowora.hr.modules.attendance.dto;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

@Value
@Builder
public class ConfirmedMonthlySummary {
    Long sourceId;
    Long employeeId;
    String summaryMonth;
    String status;
    BigDecimal workDays;
    BigDecimal actualWorkDays;
    BigDecimal absenceDays;
    BigDecimal leaveDays;
    BigDecimal paidLeaveDays;
    BigDecimal unpaidLeaveDays;
    BigDecimal overtimeHours;
    BigDecimal compTimeHours;
    BigDecimal payableOvertimeHours;
    Integer lateCount;
    Integer lateMinutes;
    Integer earlyLeaveCount;
    Integer earlyLeaveMinutes;
}
