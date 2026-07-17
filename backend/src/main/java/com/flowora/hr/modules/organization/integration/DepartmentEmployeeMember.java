package com.flowora.hr.modules.organization.integration;

public record DepartmentEmployeeMember(
        Long employeeId,
        String employeeNo,
        String name,
        Long departmentId,
        Long positionId,
        String positionName,
        String jobLevel
) {
}
