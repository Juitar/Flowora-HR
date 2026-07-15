package com.flowora.hr.modules.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EmployeeAccountSyncCommand(@NotNull Long employeeId, Long userId, @NotBlank String accountStatus,
                                         @NotBlank String requestId) {}
