package com.flowora.hr.modules.attendance.vo;

import java.math.BigDecimal;
import java.util.List;

public record AttendanceOverviewView(
        String summaryMonth,
        int monthlyEmployeeCount,
        BigDecimal actualWorkDays,
        int lateCount,
        int earlyLeaveCount,
        BigDecimal absenceDays,
        BigDecimal leaveDays,
        BigDecimal overtimeHours,
        List<StatusValue> statusDistribution,
        List<DailyAnomalyValue> anomalyTrend,
        List<LeaveTypeValue> leaveTypeDistribution
) {
    public record StatusValue(String status, long value) { }

    public record DailyAnomalyValue(String date, long value) { }

    public record LeaveTypeValue(String leaveType, BigDecimal hours) { }
}
