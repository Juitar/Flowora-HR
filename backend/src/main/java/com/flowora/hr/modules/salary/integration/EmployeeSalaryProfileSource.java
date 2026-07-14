package com.flowora.hr.modules.salary.integration;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeSalaryProfileSource(
        Long employeeId,
        boolean found,
        String reason,
        Long accountId,
        BigDecimal baseSalary,
        BigDecimal positionAllowance,
        BigDecimal performanceBase,
        BigDecimal probationRatio,
        BigDecimal socialSecurityBase,
        BigDecimal socialSecurityRate,
        BigDecimal housingFundBase,
        BigDecimal housingFundRate,
        LocalDate effectiveStartDate,
        LocalDate effectiveEndDate
) {
}
