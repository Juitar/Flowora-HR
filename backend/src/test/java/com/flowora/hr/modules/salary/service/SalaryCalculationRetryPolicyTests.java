package com.flowora.hr.modules.salary.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SalaryCalculationRetryPolicyTests {
    private final SalaryCalculationRetryPolicy policy = new SalaryCalculationRetryPolicy();
    private final LocalDateTime now = LocalDateTime.of(2026, 7, 14, 15, 0);

    @Test
    void appliesOneFiveFifteenMinuteBackoffAndBlocksThirdAutomaticFailure() {
        assertEquals(now.plusMinutes(1), policy.technicalFailure(0, false, now).nextRetryTime());
        assertEquals(now.plusMinutes(5), policy.technicalFailure(0, true, now).nextRetryTime());
        assertEquals(now.plusMinutes(15), policy.technicalFailure(1, true, now).nextRetryTime());
        var blocked = policy.technicalFailure(2, true, now);
        assertEquals("BLOCKED", blocked.status());
        assertEquals(3, blocked.retryCount());
        assertNull(blocked.nextRetryTime());
    }

    @Test
    void businessFailureNeverSchedulesRetry() {
        var decision = policy.businessFailure(0);
        assertEquals("FAILED", decision.status());
        assertNull(decision.nextRetryTime());
    }
}
