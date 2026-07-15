package com.flowora.hr.modules.process.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UrgeTaskRequest(
        @NotBlank @Size(max = 64) String requestId,
        @Size(max = 500) String comment
) {
}
