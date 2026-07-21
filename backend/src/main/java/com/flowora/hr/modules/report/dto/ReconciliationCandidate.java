package com.flowora.hr.modules.report.dto;

import java.math.BigDecimal;

public record ReconciliationCandidate(
        String dataDomain,
        String sourceType,
        Long sourceId,
        Long departmentId,
        BigDecimal expected,
        BigDecimal actual,
        boolean money
) {
}
