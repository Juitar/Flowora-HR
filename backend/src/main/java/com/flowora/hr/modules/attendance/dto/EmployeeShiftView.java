package com.flowora.hr.modules.attendance.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record EmployeeShiftView(Long id, Long employeeId, LocalDate shiftDate,
                                Long attendanceGroupId, String shiftType,
                                LocalTime onDutyTime, LocalTime offDutyTime,
                                String status, String remark) {
}
