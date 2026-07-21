package com.flowora.hr.modules.report.integration;

import java.time.LocalDate;

public record ReportEmployeeDimensionSource(
        Long employeeId,
        String employeeNo,
        String name,
        Long departmentId,
        String employmentStatus,
        LocalDate entryDate,
        Long version
) {
}
