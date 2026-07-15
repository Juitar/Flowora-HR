package com.flowora.hr.modules.organization.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MoveDepartmentRequest(
        Long targetParentDepartmentId,
        @NotNull @Min(0) @Max(1_000_000) Integer sortOrder,
        @NotBlank String version
) {
}
