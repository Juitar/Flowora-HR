package com.flowora.hr.modules.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record RepairApplicationCommand(@NotNull LocalDate workDate,
                                       @NotBlank String checkType,
                                       @NotNull LocalDateTime repairTime,
                                       @NotBlank @Size(max = 500) String reason,
                                       @NotBlank @Size(max = 64) String requestId) {
}
