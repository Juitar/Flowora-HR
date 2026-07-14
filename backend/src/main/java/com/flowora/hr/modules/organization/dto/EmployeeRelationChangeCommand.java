package com.flowora.hr.modules.organization.dto;

import com.flowora.hr.modules.organization.enums.EmployeeRelationChangeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record EmployeeRelationChangeCommand(
        @NotNull Long employeeId,
        Long departmentId,
        Long positionId,
        @NotNull LocalDateTime effectiveTime,
        @NotNull EmployeeRelationChangeType changeType,
        Integer expectedRelationVersion,
        @NotBlank String processId,
        @NotBlank String requestId
) {
}
