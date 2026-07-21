package com.flowora.hr.modules.attendance.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record DailySummaryView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                               @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
                               LocalDate workDate,
                               LocalDateTime onDutyTime, LocalDateTime offDutyTime,
                               Integer lateMinutes, Integer earlyLeaveMinutes,
                               BigDecimal absenceHours, BigDecimal leaveHours,
                               BigDecimal overtimeHours, String attendanceResult,
                               LocalDateTime calcTime) {
}
