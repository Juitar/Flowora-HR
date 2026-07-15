package com.flowora.hr.modules.permission.service;

import java.time.LocalDateTime;

public interface RoleUserResolver {
    ResolvedRoleUser resolveUnique(String roleCode, String businessModule,
                                   Long departmentId, LocalDateTime effectiveTime);

    record ResolvedRoleUser(Long userId, Long employeeId, String displayName) {
    }
}
