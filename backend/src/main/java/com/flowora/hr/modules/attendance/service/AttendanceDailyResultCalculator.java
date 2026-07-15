package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.service.AttendanceRuleResolver.AttendanceRule;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

@Component
public class AttendanceDailyResultCalculator {
    public DailyResult calculate(boolean isWorkday, AttendanceRule rule,
                                 LocalDateTime onDuty, LocalDateTime offDuty) {
        if (!isWorkday) {
            return new DailyResult(null, null, 0, 0, "NORMAL");
        }
        if (rule.isField()) {
            return new DailyResult(null, null, 0, 0, "FIELD");
        }
        if (onDuty == null || offDuty == null) {
            return new DailyResult(onDuty, offDuty, 0, 0, "ABSENCE");
        }
        if ("FLEXIBLE".equals(rule.workType())) {
            return new DailyResult(onDuty, offDuty, 0, 0, "NORMAL");
        }
        LocalDateTime expectedOnDuty = LocalDateTime.of(onDuty.toLocalDate(), rule.onDutyTime());
        LocalDateTime expectedOffDuty = LocalDateTime.of(offDuty.toLocalDate(), rule.offDutyTime());
        int lateMinutes = positiveMinutes(expectedOnDuty, onDuty);
        int earlyLeaveMinutes = positiveMinutes(offDuty, expectedOffDuty);
        boolean late = lateMinutes > rule.lateThresholdMinutes();
        boolean earlyLeave = earlyLeaveMinutes > rule.earlyLeaveThresholdMinutes();
        String result = late && earlyLeave ? "MIXED" : late ? "LATE" : earlyLeave ? "EARLY_LEAVE" : "NORMAL";
        return new DailyResult(onDuty, offDuty, late ? lateMinutes : 0, earlyLeave ? earlyLeaveMinutes : 0, result);
    }

    private int positiveMinutes(LocalDateTime start, LocalDateTime end) {
        return (int) Math.max(0, Duration.between(start, end).toMinutes());
    }

    public record DailyResult(LocalDateTime onDutyTime, LocalDateTime offDutyTime,
                              int lateMinutes, int earlyLeaveMinutes, String attendanceResult) {
    }
}
