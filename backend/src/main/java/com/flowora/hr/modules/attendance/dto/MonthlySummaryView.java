package com.flowora.hr.modules.attendance.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MonthlySummaryView(Long id, Long employeeId, String summaryMonth,
                                 BigDecimal workDays, BigDecimal actualWorkDays,
                                 Integer lateCount, Integer lateMinutes,
                                 Integer earlyLeaveCount, Integer earlyLeaveMinutes,
                                 BigDecimal absenceDays, BigDecimal leaveDays,
                                 BigDecimal paidLeaveDays, BigDecimal unpaidLeaveDays,
                                 BigDecimal overtimeHours, BigDecimal compTimeHours,
                                 BigDecimal payableOvertimeHours, String status,
                                 Long reviewerId, LocalDateTime reviewTime) {
}
