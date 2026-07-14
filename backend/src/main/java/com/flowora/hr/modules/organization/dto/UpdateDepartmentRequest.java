package com.flowora.hr.modules.organization.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateDepartmentRequest(
        @Size(min = 1, max = 64) String name,
        Long managerId,
        @Min(0) @Max(1_000_000) Integer sortOrder,
        @Size(max = 256) String description
) {
}
