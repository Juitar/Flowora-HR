package com.flowora.hr.modules.process.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record StartProcessRequest(
        @NotBlank @Size(max = 32) String processType,
        @NotBlank @Size(max = 64) String businessModule,
        @NotNull Long businessId,
        @NotBlank @Size(max = 128) String businessCode,
        @NotBlank @Size(max = 128) String title,
        @NotBlank @Size(max = 128) String callbackKey,
        Map<String, Object> variables,
        @NotBlank @Size(max = 64) String requestId,
        @NotNull Integer submitRound,
        ProcessRoutingContext routingContext
) {
}
