package com.flowora.hr.modules.organization.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdatePositionRequest(
        @Size(min = 1, max = 64) String name,
        String sequence,
        Long departmentId,
        Long parentPositionId,
        @Size(min = 4, max = 32) String levelRange,
        @Min(1) @Max(24) Integer defaultProbation,
        @Size(max = 256) String description
) {
}
