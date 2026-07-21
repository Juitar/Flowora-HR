package com.flowora.hr.modules.permission.service;

import java.time.LocalDateTime;
import java.util.List;

public interface RoleUserResolver {
    List<ResolvedRoleUser> resolveCandidates(String roleCode, String businessModule,
                                             Long targetDepartmentId, Long targetEmployeeId,
                                             String permissionCode, LocalDateTime effectiveTime);

    ResolvedRoleUser resolveUnique(String roleCode, String businessModule,
                                   Long departmentId, LocalDateTime effectiveTime);

    record ResolvedRoleUser(Long userId, Long employeeId, String displayName,
                            String scopeType, int scopeDataVersion) {
        public ResolvedRoleUser(Long userId, Long employeeId, String displayName) {
            this(userId, employeeId, displayName, "UNKNOWN", 0);
        }
    }
}
