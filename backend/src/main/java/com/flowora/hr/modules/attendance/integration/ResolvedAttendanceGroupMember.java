package com.flowora.hr.modules.attendance.integration;

import java.time.LocalDate;

public record ResolvedAttendanceGroupMember(Long employeeId, LocalDate effectiveStartDate,
                                            LocalDate effectiveEndDate) {
}
