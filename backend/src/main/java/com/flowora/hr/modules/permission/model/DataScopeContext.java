package com.flowora.hr.modules.permission.model;

import java.util.Set;

public record DataScopeContext(
        boolean allowed,
        String scopeType,
        Set<Long> rootDepartmentIds,
        Set<Long> departmentIds,
        int dataVersion,
        String reasonCode
) {
    public DataScopeContext {
        rootDepartmentIds = rootDepartmentIds == null ? Set.of() : Set.copyOf(rootDepartmentIds);
        departmentIds = departmentIds == null ? Set.of() : Set.copyOf(departmentIds);
    }
}
