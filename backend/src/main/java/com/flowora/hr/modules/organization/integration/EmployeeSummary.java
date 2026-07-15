package com.flowora.hr.modules.organization.integration;

public record EmployeeSummary(
        Long employeeId,
        String employeeNo,
        String name,
        Long departmentId,
        Long positionId,
        String positionName,
        String jobLevel,
        String employmentStatus
) {
    public boolean activeForOrganization() {
        return "PROBATION".equals(employmentStatus)
                || "REGULAR".equals(employmentStatus)
                || "PENDING_LEAVE".equals(employmentStatus);
    }
}
