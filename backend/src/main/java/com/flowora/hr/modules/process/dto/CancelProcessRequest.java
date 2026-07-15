package com.flowora.hr.modules.process.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CancelProcessRequest(
        @NotNull @Min(0) Integer version,
        @NotBlank @Size(max = 64) String requestId,
        @Size(max = 500) String reason
) {
}
