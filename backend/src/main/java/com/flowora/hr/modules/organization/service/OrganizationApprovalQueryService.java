package com.flowora.hr.modules.organization.service;

public interface OrganizationApprovalQueryService {
    DepartmentManagerRef departmentManager(Long departmentId);

    record DepartmentManagerRef(Long departmentId, Long managerEmployeeId) {
    }
}
