package com.flowora.hr.modules.organization.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateDepartmentRequest(
        @NotBlank @Size(max = 64) String name,
        @NotBlank @Size(max = 8) String code,
        Long parentId,
        Long managerId,
        @NotNull @Min(0) @Max(1_000_000) Integer sortOrder,
        @Size(max = 256) String description
) {
}
