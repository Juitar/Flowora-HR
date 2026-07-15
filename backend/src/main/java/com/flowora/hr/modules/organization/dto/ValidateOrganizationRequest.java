package com.flowora.hr.modules.organization.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record ValidateOrganizationRequest(
        @NotEmpty @Size(max = 500) List<Long> departmentIds,
        @Size(max = 500) List<Long> positionIds,
        LocalDateTime effectiveTime
) {
}
