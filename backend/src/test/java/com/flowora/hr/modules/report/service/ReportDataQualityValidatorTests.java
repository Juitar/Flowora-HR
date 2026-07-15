package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.AttendanceQualitySource;
import com.flowora.hr.modules.report.dto.DepartmentSummaryCandidate;
import com.flowora.hr.modules.report.dto.ReconciliationCandidate;
import com.flowora.hr.modules.report.dto.SalaryQualitySource;
import com.flowora.hr.modules.report.service.impl.ReportDataQualityValidatorImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportDataQualityValidatorTests {
    private final ReportDataQualityValidator validator = new ReportDataQualityValidatorImpl();

    @Test
    void rejectsNegativeMetricsAndOutOfRangeAttendanceRate() {
        var result = validator.validateDepartmentSummary(new DepartmentSummaryCandidate(
                10L, "2026-07", 20, 1, 0, new BigDecimal("1.0001"),
                -1, 0, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("100.00"),
                new BigDecimal("5.00")));

        assertTrue(result.hasErrors());
        assertEquals("INVALID", result.qualityStatus());
        assertTrue(result.violations().stream()
                .anyMatch(item -> "NEGATIVE_VALUE".equals(item.ruleCode())));
        assertTrue(result.violations().stream()
                .anyMatch(item -> "ATTENDANCE_RATE_OUT_OF_RANGE".equals(item.ruleCode())));
    }

    @Test
    void acceptsOnlyConfirmedOrLockedAttendanceAndDetectsDuplicates() {
        var first = attendance(1L, 100L, "CONFIRMED");
        var duplicate = attendance(2L, 100L, "GENERATED");

        var result = validator.validateAttendanceSources("2026-07", List.of(first, duplicate));

        assertTrue(result.violations().stream().anyMatch(item -> "DUPLICATE_SOURCE".equals(item.ruleCode())));
        assertTrue(result.violations().stream().anyMatch(item -> "SOURCE_STATUS_INVALID".equals(item.ruleCode())));
    }

    @Test
    void appliesEstimatedAndActualSalaryStatusCalibers() {
        var source = new SalaryQualitySource(1L, 10L, "2026-07", "PUBLISHED", new BigDecimal("2000"));

        assertFalse(validator.validateSalarySources("2026-07", "ESTIMATED", List.of(source)).hasErrors());
        assertTrue(validator.validateSalarySources("2026-07", "ACTUAL", List.of(source)).hasErrors());
    }

    @Test
    void usesMoneyToleranceAndExactToleranceForOtherMetrics() {
        var money = new ReconciliationCandidate("SALARY", "SALARY_BATCH", 1L, 10L,
                new BigDecimal("100.00"), new BigDecimal("100.01"), true);
        var count = new ReconciliationCandidate("REPORT", "DEPT_MONTHLY_SUMMARY", null, 10L,
                new BigDecimal("10"), new BigDecimal("10.01"), false);

        assertFalse(validator.validateReconciliation(money).hasErrors());
        assertTrue(validator.validateReconciliation(count).hasErrors());
    }

    @Test
    void returnsNullForZeroDenominatorInsteadOfFakeZero() {
        assertNull(validator.divideOrNull(BigDecimal.TEN, BigDecimal.ZERO, 4));
        assertEquals(new BigDecimal("0.5000"),
                validator.divideOrNull(BigDecimal.ONE, new BigDecimal("2"), 4));
    }

    private AttendanceQualitySource attendance(Long sourceId, Long employeeId, String status) {
        return new AttendanceQualitySource(sourceId, employeeId, 10L, "2026-07", status,
                new BigDecimal("22"), new BigDecimal("20"), 1, 0,
                BigDecimal.ZERO, new BigDecimal("2.0"));
    }
}
