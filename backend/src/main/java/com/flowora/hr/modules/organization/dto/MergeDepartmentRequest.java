package com.flowora.hr.modules.organization.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import java.util.List;

public record MergeDepartmentRequest(
        @NotNull Long sourceId,
        @NotNull Long targetId,
        @NotNull @AssertTrue Boolean confirmed,
        List<@Valid MergeEmployeePositionMapping> employeePositionMappings
) {
}
