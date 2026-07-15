package com.flowora.hr.modules.attendance.dto;

import java.time.LocalDate;

public record AnnualLeaveLifecycleCommand(
        String eventId,
        String eventType,
        Long employeeId,
        LocalDate hireDate,
        LocalDate effectiveDate
) {
}
