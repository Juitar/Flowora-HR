package com.flowora.hr.modules.attendance.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LeaveApplicationCommand(@NotBlank String leaveType,
                                      @NotNull LocalDateTime startTime,
                                      @NotNull LocalDateTime endTime,
                                      @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal durationHours,
                                      @NotBlank @Size(max = 500) String reason,
                                      Long attachmentId,
                                      @NotBlank @Size(max = 64) String requestId) {
}
