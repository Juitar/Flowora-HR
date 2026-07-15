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
    void calculatesLateAndEarlyLeaveOnlyBeyondThreshold() {
        var result = calculator.calculate(true, fixedRule,
                LocalDateTime.of(2026, 7, 14, 9, 20), LocalDateTime.of(2026, 7, 14, 17, 40));
        assertEquals("MIXED", result.attendanceResult());
        assertEquals(20, result.lateMinutes());
        assertEquals(20, result.earlyLeaveMinutes());
    }

    @Test
    void fieldAndRestDayDoNotRequirePunches() {
        var fieldRule = new AttendanceRule(1L, "FIELD", null, null, null, null, null, 15, 15, false);
        assertEquals("FIELD", calculator.calculate(true, fieldRule, null, null).attendanceResult());
        assertEquals("NORMAL", calculator.calculate(false, fixedRule, null, null).attendanceResult());
    }
}
