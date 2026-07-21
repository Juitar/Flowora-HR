package com.flowora.hr.modules.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record CreateAccountCommand(
        @NotNull Long employeeId,
        @NotBlank @Size(max = 32) String employeeNo,
        @Size(max = 32) String mobile,
        @Email @Size(max = 128) String email,
        @NotNull LocalDateTime effectiveTime,
        @NotBlank @Size(max = 64) String requestId
) {
}
