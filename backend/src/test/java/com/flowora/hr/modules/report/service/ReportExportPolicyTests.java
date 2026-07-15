package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportExportPolicyTests {
    private final ReportExportPolicy policy = new ReportExportPolicy();

    @Test
    void recognizesOnlyTheFiveDocumentedReportTypes() {
        policy.validateReportType("ATTENDANCE_MONTHLY");
        policy.validateReportType("SALARY_DETAIL");
        policy.validateReportType("SALARY_BANK_PAYMENT");
        policy.validateReportType("HR_OVERVIEW");
        policy.validateReportType("COST_ANALYSIS");
        assertThrows(BusinessException.class, () -> policy.validateReportType("CUSTOM"));
    }

    @Test
    void requiresAsyncOnlyAboveFiveThousandRowsAndExpiresAfterSevenDays() {
        assertFalse(policy.mustRunAsynchronously(5_000));
        assertTrue(policy.mustRunAsynchronously(5_001));
        LocalDateTime completed = LocalDateTime.of(2026, 7, 14, 15, 0);
        assertEquals(completed.plusDays(7), policy.expireAt(completed));
    }

    @Test
    void requiresPaymentDateOnlyForBankPaymentExport() {
        policy.validateQueryParams("SALARY_DETAIL", Map.of());
        policy.validateQueryParams("SALARY_BANK_PAYMENT", Map.of("paymentDate", "2026-07-31"));
        assertThrows(BusinessException.class,
                () -> policy.validateQueryParams("SALARY_BANK_PAYMENT", Map.of()));
        assertThrows(BusinessException.class,
                () -> policy.validateQueryParams("SALARY_BANK_PAYMENT", Map.of("paymentDate", "2026-07")));
        assertThrows(BusinessException.class,
                () -> policy.validateQueryParams("SALARY_BANK_PAYMENT", Map.of(
                        "paymentDate", "2026-07-31", "bankAccount", "must-not-be-stored")));
    }
}
