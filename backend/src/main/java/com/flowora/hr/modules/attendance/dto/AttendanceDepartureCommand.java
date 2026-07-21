package com.flowora.hr.modules.attendance.dto;

import java.time.LocalDate;

public record AttendanceDepartureCommand(Long employeeId, LocalDate effectiveEndDate, String requestId) {
}
