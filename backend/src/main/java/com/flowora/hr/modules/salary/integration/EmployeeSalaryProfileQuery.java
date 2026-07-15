package com.flowora.hr.modules.salary.integration;

import java.time.LocalDate;
import java.util.List;

public record EmployeeSalaryProfileQuery(
        List<Long> employeeIds,
        String salaryMonth,
        LocalDate effectiveDate,
        String requestId
) {
}
