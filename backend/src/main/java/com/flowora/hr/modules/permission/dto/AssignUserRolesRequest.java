package com.flowora.hr.modules.permission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AssignUserRolesRequest(
        @NotEmpty List<@NotNull Long> roleIds,
        @NotNull Integer version,
        @NotBlank String requestId
) {
}
