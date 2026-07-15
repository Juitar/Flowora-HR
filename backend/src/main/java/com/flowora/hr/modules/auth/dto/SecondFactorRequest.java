package com.flowora.hr.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SecondFactorRequest(
        @NotBlank String purpose,
        @NotNull Long businessId,
        @NotBlank String password,
        @NotBlank String requestId
) {
}
