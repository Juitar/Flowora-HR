package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AttendanceDurationAllocatorTests {
    private final AttendanceDurationAllocator allocator = new AttendanceDurationAllocator();

    @Test
    void allocatesEightHoursPerWorkdayAndSkipsWeekend() {
        var result = allocator.allocateLeave(LocalDateTime.of(2026, 7, 17, 9, 0),
                LocalDateTime.of(2026, 7, 21, 18, 0), new BigDecimal("20"),
                date -> date.getDayOfWeek() != DayOfWeek.SATURDAY && date.getDayOfWeek() != DayOfWeek.SUNDAY);

        assertEquals(new BigDecimal("8.00"), result.get(LocalDate.of(2026, 7, 17)));
        assertFalse(result.containsKey(LocalDate.of(2026, 7, 18)));
        assertEquals(new BigDecimal("4.00"), result.get(LocalDate.of(2026, 7, 21)));
    }

    @Test
    void rejectsDurationThatCannotFitWorkdaysInRange() {
        assertThrows(BusinessException.class, () -> allocator.allocateLeave(
                LocalDateTime.of(2026, 7, 18, 9, 0), LocalDateTime.of(2026, 7, 19, 18, 0),
                new BigDecimal("8"), date -> false));
    }

    @Test
    void allocatesElapsedDurationAcrossDatesWithoutLosingHundredths() {
        var result = allocator.allocateElapsed(LocalDateTime.of(2026, 7, 31, 20, 0),
                LocalDateTime.of(2026, 8, 1, 4, 0), new BigDecimal("7.99"));

        assertEquals(new BigDecimal("3.99"), result.get(LocalDate.of(2026, 7, 31)));
        assertEquals(new BigDecimal("4.00"), result.get(LocalDate.of(2026, 8, 1)));
        assertEquals(new BigDecimal("7.99"), result.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }
}
