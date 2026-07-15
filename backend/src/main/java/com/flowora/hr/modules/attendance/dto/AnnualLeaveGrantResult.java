package com.flowora.hr.modules.attendance.dto;

import java.math.BigDecimal;

public record AnnualLeaveGrantResult(
        BigDecimal entitlementHours,
        BigDecimal remainingHours,
        BigDecimal overdrawHours
) {
}
