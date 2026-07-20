package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.service.AttendanceRuleResolver.AttendanceRule;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AttendanceDailyResultCalculatorTests {
    private final AttendanceDailyResultCalculator calculator = new AttendanceDailyResultCalculator();
    private final AttendanceRule fixedRule = new AttendanceRule(1L, "FIXED", LocalTime.of(9, 0), LocalTime.of(18, 0),
            LocalTime.of(7, 0), LocalTime.of(22, 0), null, 15, 15, false);

    @Test
    void marksSevereLateAndEarlyLeaveAsAFullDayAbsence() {
        var result = calculator.calculate(true, fixedRule,
                LocalDateTime.of(2026, 7, 14, 9, 20), LocalDateTime.of(2026, 7, 14, 17, 40));
        assertEquals("ABSENCE", result.attendanceResult());
        assertEquals(8, result.absenceHours());
        assertEquals(20, result.lateMinutes());
        assertEquals(20, result.earlyLeaveMinutes());
    }

    @Test
    void distinguishesMissingOnDutyAndOffDutyAsHalfDayAbsence() {
        var missingOnDuty = calculator.calculate(true, fixedRule, null,
                LocalDateTime.of(2026, 7, 14, 18, 0));
        var missingOffDuty = calculator.calculate(true, fixedRule,
                LocalDateTime.of(2026, 7, 14, 9, 0), null);
        assertEquals("MISSING_ON_DUTY", missingOnDuty.attendanceResult());
        assertEquals(4, missingOnDuty.absenceHours());
        assertEquals("MISSING_OFF_DUTY", missingOffDuty.attendanceResult());
        assertEquals(4, missingOffDuty.absenceHours());
    }

    @Test
    void keepsSmallLatenessAsLateButEscalatesBeyondThresholdToHalfDayAbsence() {
        var late = calculator.calculate(true, fixedRule,
                LocalDateTime.of(2026, 7, 14, 9, 10), LocalDateTime.of(2026, 7, 14, 18, 0));
        var severeLate = calculator.calculate(true, fixedRule,
                LocalDateTime.of(2026, 7, 14, 9, 16), LocalDateTime.of(2026, 7, 14, 18, 0));
        assertEquals("LATE", late.attendanceResult());
        assertEquals("ABSENCE_HALF", severeLate.attendanceResult());
        assertEquals(4, severeLate.absenceHours());
    }

    @Test
    void fieldAndRestDayDoNotRequirePunches() {
        var fieldRule = new AttendanceRule(1L, "FIELD", null, null, null, null, null, 15, 15, false);
        assertEquals("FIELD", calculator.calculate(true, fieldRule, null, null).attendanceResult());
        assertEquals("NORMAL", calculator.calculate(false, fixedRule, null, null).attendanceResult());
    }
}
