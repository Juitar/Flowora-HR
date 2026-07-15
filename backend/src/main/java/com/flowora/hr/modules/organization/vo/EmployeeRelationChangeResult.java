package com.flowora.hr.modules.organization.vo;

import java.util.Set;

public record EmployeeRelationChangeResult(
        int relationVersion,
        String organizationVersion,
        Set<Long> affectedDepartmentIds
) {
}
