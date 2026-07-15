package com.flowora.hr.modules.permission.dto;

import java.time.LocalDateTime;

public record DataScopeResolveRequest(
        Long userId,
        Long employeeId,
        String moduleCode,
        String permissionCode,
        Long targetDepartmentId,
        Long targetEmployeeId,
        LocalDateTime effectiveTime,
        String requestId
) {
}
