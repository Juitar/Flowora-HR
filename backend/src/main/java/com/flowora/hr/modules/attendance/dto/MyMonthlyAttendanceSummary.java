package com.flowora.hr.modules.attendance.dto;

import java.math.BigDecimal;

/**
 * Employee self-service monthly attendance summary.
 * This deliberately contains no employee identifier so callers cannot use it
 * to derive or disclose another employee's attendance data.
 */
public record MyMonthlyAttendanceSummary(
        BigDecimal workDays,
        BigDecimal actualWorkDays,
        Integer lateCount,
        Integer lateMinutes,
        Integer earlyLeaveCount,
        Integer earlyLeaveMinutes,
        BigDecimal absenceDays,
        BigDecimal leaveDays,
        BigDecimal overtimeHours,
        BigDecimal compTimeHours,
        String status) {
}
