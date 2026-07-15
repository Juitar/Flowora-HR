package com.flowora.hr.modules.process.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StartProcessRequest(
        @NotBlank @Size(max = 32) String processType,
        @NotBlank @Size(max = 128) String businessKey,
        @NotBlank @Size(max = 128) String title,
        @Size(max = 2000) String businessSummary,
        @NotBlank @Size(max = 64) String requestId,
        ProcessRoutingContext routingContext
) {
}
