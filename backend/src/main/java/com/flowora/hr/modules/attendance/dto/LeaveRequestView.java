package com.flowora.hr.modules.attendance.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LeaveRequestView(Long id, String businessCode, String leaveType, LocalDateTime startTime,
                               LocalDateTime endTime, BigDecimal durationHours, String reason,
                               String approvalStatus, Long processInstanceId, LocalDateTime submitTime) {
}
