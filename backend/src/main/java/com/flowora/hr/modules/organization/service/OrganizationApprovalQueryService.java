package com.flowora.hr.modules.organization.service;

public interface OrganizationApprovalQueryService {
    DepartmentManagerRef departmentManager(Long departmentId);
    DepartmentManagerRef departmentManagerByCode(String departmentCode);

    record DepartmentManagerRef(Long departmentId, Long managerEmployeeId) {
    }
}
