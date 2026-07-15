package com.flowora.hr.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record DisableAccountCommand(
        @NotNull Long employeeId,
        @NotBlank @Size(max = 32) String employeeNo,
        @NotBlank @Size(max = 128) String reason,
        @NotNull LocalDateTime effectiveTime,
        @NotBlank @Size(max = 64) String requestId
) {
}
