package com.flowora.hr.modules.organization.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreatePositionRequest(
        @NotBlank @Size(max = 64) String name,
        @NotBlank String sequence,
        Long departmentId,
        Long parentPositionId,
        @NotBlank @Size(max = 32) String levelRange,
        @NotNull @Min(1) @Max(24) Integer defaultProbation,
        @Size(max = 256) String description
) {
}
