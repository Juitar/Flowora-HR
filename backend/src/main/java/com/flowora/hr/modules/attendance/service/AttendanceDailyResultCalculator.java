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
            return new DailyResult(null, null, 0, 0, "NORMAL", 0);
        }
        if (rule.isField()) {
            return new DailyResult(null, null, 0, 0, "FIELD", 0);
        }
        if (onDuty == null && offDuty == null) {
            return new DailyResult(null, null, 0, 0, "ABSENCE", 8);
        }
        if (onDuty == null) {
            return new DailyResult(null, offDuty, 0, 0, "MISSING_ON_DUTY", 4);
        }
        if (offDuty == null) {
            return new DailyResult(onDuty, null, 0, 0, "MISSING_OFF_DUTY", 4);
        }
        if ("FLEXIBLE".equals(rule.workType())) {
            return new DailyResult(onDuty, offDuty, 0, 0, "NORMAL", 0);
        }
        LocalDateTime expectedOnDuty = LocalDateTime.of(onDuty.toLocalDate(), rule.onDutyTime());
        LocalDateTime expectedOffDuty = LocalDateTime.of(offDuty.toLocalDate(), rule.offDutyTime());
        int lateMinutes = positiveMinutes(expectedOnDuty, onDuty);
        int earlyLeaveMinutes = positiveMinutes(offDuty, expectedOffDuty);
        boolean lateAbsence = lateMinutes > rule.lateThresholdMinutes();
        boolean earlyAbsence = earlyLeaveMinutes > rule.earlyLeaveThresholdMinutes();
        boolean late = lateMinutes > 0 && !lateAbsence;
        boolean earlyLeave = earlyLeaveMinutes > 0 && !earlyAbsence;
        int absenceHours = lateAbsence && earlyAbsence ? 8 : lateAbsence || earlyAbsence ? 4 : 0;
        String result = absenceHours == 8 ? "ABSENCE" : absenceHours == 4 ? "ABSENCE_HALF"
                : late && earlyLeave ? "MIXED" : late ? "LATE" : earlyLeave ? "EARLY_LEAVE" : "NORMAL";
        return new DailyResult(onDuty, offDuty, lateMinutes, earlyLeaveMinutes, result, absenceHours);
    }

    private int positiveMinutes(LocalDateTime start, LocalDateTime end) {
        return (int) Math.max(0, Duration.between(start, end).toMinutes());
    }

    public record DailyResult(LocalDateTime onDutyTime, LocalDateTime offDutyTime,
                              int lateMinutes, int earlyLeaveMinutes, String attendanceResult, int absenceHours) {
    }
}
