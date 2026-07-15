package com.flowora.hr.modules.permission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AssignRolePermissionsRequest(
        @NotNull List<@NotNull Long> permissionIds,
        @NotNull Integer version,
        @NotBlank String requestId
) {
}
