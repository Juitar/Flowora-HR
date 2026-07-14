package com.flowora.hr.modules.attendance.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OvertimeApplicationCommand(LocalDateTime startTime, LocalDateTime endTime,
                                         BigDecimal durationHours, String convertType,
                                         String reason, String requestId) {
}
