package com.flowora.hr.modules.attendance.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record AttendanceApplicationView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                        String applicationType, String businessCode,
                                        @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
                                        String subtype, LocalDate workDate,
                                        LocalDateTime startTime, LocalDateTime endTime,
                                        BigDecimal durationHours, String reason,
                                        String approvalStatus,
                                        @JsonSerialize(using = ToStringSerializer.class) Long processInstanceId,
                                        LocalDateTime submitTime) {
}
