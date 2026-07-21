package com.flowora.hr.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 32) String employeeNo,
        @NotBlank @Size(max = 128) String password,
        @NotBlank @Size(max = 128) String captchaKey,
        @NotBlank @Size(max = 16) String captchaCode
) {
}
