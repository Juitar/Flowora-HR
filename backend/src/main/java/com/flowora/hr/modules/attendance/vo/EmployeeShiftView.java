package com.flowora.hr.modules.attendance.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDate;
import java.time.LocalTime;

public record EmployeeShiftView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                @JsonSerialize(using = ToStringSerializer.class) Long employeeId, LocalDate shiftDate,
                                @JsonSerialize(using = ToStringSerializer.class) Long attendanceGroupId, String shiftType,
                                LocalTime onDutyTime, LocalTime offDutyTime,
                                String status, String remark) {
}
