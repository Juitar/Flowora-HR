package com.flowora.hr.modules.attendance.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MonthlySummaryView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                 @JsonSerialize(using = ToStringSerializer.class) Long employeeId, String summaryMonth,
                                 BigDecimal workDays, BigDecimal actualWorkDays,
                                 Integer lateCount, Integer lateMinutes,
                                 Integer earlyLeaveCount, Integer earlyLeaveMinutes,
                                 BigDecimal absenceDays, BigDecimal leaveDays,
                                 BigDecimal paidLeaveDays, BigDecimal unpaidLeaveDays,
                                 BigDecimal overtimeHours, BigDecimal compTimeHours,
                                 BigDecimal payableOvertimeHours, String status,
                                 @JsonSerialize(using = ToStringSerializer.class) Long reviewerId, LocalDateTime reviewTime) {
}
