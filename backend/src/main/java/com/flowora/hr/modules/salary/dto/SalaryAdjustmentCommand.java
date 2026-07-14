package com.flowora.hr.modules.salary.dto;

import java.math.BigDecimal;

public record SalaryAdjustmentCommand(
        Long employeeId,
        Long salaryItemId,
        BigDecimal afterAmount,
        String reason,
        Long operatorId,
        Integer version
) {
}
