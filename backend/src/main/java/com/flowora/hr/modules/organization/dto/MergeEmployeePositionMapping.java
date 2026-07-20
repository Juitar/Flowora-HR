package com.flowora.hr.modules.organization.dto;

import jakarta.validation.constraints.NotNull;

/** Target-department position selected for one directly assigned employee during a department merge. */
public record MergeEmployeePositionMapping(
        @NotNull Long employeeId,
        @NotNull Long targetPositionId
) {
}
