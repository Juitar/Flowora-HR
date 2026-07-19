package com.flowora.hr.modules.attendance.facade;

import java.math.BigDecimal;

/** Personal monthly attendance view. It intentionally contains no employee identifier. */
public record MyMonthlyAttendanceSummary(
        BigDecimal scheduledWorkDays,
        BigDecimal actualWorkDays,
        Integer lateCount,
        Integer lateMinutes,
        Integer earlyLeaveCount,
        Integer earlyLeaveMinutes,
        BigDecimal leaveDays,
        BigDecimal overtimeHours,
        BigDecimal absenceDays,
        BigDecimal compTimeHours,
        String status) {
}
