package com.flowora.hr.modules.attendance.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AttendanceRecordView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                   @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
                                   LocalDate workDate, String checkType,
                                   LocalDateTime checkTime, String status, String abnormalReason) {
}
