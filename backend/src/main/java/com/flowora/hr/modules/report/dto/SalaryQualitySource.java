package com.flowora.hr.modules.report.dto;

import java.math.BigDecimal;

public record SalaryQualitySource(
        Long sourceId,
        Long departmentId,
        String salaryMonth,
        String status,
        BigDecimal salaryCost
) {
}
