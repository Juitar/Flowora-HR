package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.TrustedReportValue;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrustedReportFallbackPolicyTests {
    private final TrustedReportFallbackPolicy policy = new TrustedReportFallbackPolicy();

    @Test
    void returnsCurrentDataWhenValidationPasses() {
        LocalDateTime now = LocalDateTime.of(2026, 7, 14, 17, 0);

        var response = policy.build("current", now, 0, null);

        assertEquals("VALID", response.dataQualityStatus());
        assertEquals("current", response.data());
        assertFalse(response.fallbackUsed());
    }

    @Test
    void returnsHistoricalValidDataAsDegradedWithoutChangingSnapshotStatus() {
        LocalDateTime previous = LocalDateTime.of(2026, 7, 13, 17, 0);

        var response = policy.build("invalid", LocalDateTime.now(), 2,
                new TrustedReportValue<>("trusted", previous));

        assertEquals("DEGRADED", response.dataQualityStatus());
        assertEquals("trusted", response.data());
        assertEquals(previous, response.dataAsOf());
        assertEquals(2, response.qualityIssueCount());
        assertTrue(response.fallbackUsed());
    }

    @Test
    void neverFakesZeroDataWhenNoTrustedSnapshotExists() {
        var response = policy.build(0, LocalDateTime.now(), 1, null);

        assertEquals("INVALID", response.dataQualityStatus());
        assertNull(response.data());
        assertFalse(response.fallbackUsed());
    }
}
