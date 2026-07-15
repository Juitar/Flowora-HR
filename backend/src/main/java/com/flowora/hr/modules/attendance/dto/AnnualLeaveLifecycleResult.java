package com.flowora.hr.modules.attendance.dto;

import java.math.BigDecimal;

public record AnnualLeaveLifecycleResult(
        Long employeeId,
        int balanceYear,
        BigDecimal entitlementHours,
        BigDecimal remainingHours,
        BigDecimal overdrawHours,
        boolean manualSalaryAdjustmentRequired,
        boolean duplicate
) {
}
