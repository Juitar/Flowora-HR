package com.flowora.hr.modules.attendance.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LeaveRequestView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                               String businessCode, String leaveType, LocalDateTime startTime,
                               LocalDateTime endTime, BigDecimal durationHours, String reason,
                               String approvalStatus,
                               @JsonSerialize(using = ToStringSerializer.class) Long processInstanceId,
                               LocalDateTime submitTime) {
}
