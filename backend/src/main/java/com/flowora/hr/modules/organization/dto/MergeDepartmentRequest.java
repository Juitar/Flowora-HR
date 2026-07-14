package com.flowora.hr.modules.organization.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public record MergeDepartmentRequest(
        @NotNull Long sourceId,
        @NotNull Long targetId,
        @NotNull @AssertTrue Boolean confirmed
) {
}
