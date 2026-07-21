package com.flowora.hr.modules.organization.integration;

import java.time.LocalDate;

public record EmployeeSummary(
        Long employeeId,
        String employeeNo,
        String name,
        Long departmentId,
        Long positionId,
        String positionName,
        String jobLevel,
        String employmentStatus,
        LocalDate entryDate,
        Long version
) {
    public EmployeeSummary(Long employeeId, String employeeNo, String name, Long departmentId,
                           Long positionId, String positionName, String jobLevel,
                           String employmentStatus) {
        this(employeeId, employeeNo, name, departmentId, positionId, positionName, jobLevel,
                employmentStatus, null, null);
    }

    public boolean activeForOrganization() {
        return "PROBATION".equals(employmentStatus)
                || "REGULAR".equals(employmentStatus)
                || "PENDING_LEAVE".equals(employmentStatus);
    }
}
