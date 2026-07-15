package com.flowora.hr.modules.salary.dto;

import java.time.LocalDate;
import java.util.List;

public record SalaryAccountCommand(
        String accountName,
        String description,
        String scopeType,
        List<Long> scopeValues,
        LocalDate effectiveDate,
        String status,
        Long operatorId
) {
}
