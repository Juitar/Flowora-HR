package com.flowora.hr.modules.attendance.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LeaveApplicationCommand(String leaveType, LocalDateTime startTime, LocalDateTime endTime,
                                      BigDecimal durationHours, String reason, Long attachmentId,
                                      String requestId) {
}
