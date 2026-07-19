package com.flowora.hr.modules.organization.service;

public interface OrganizationApprovalQueryService {
    DepartmentManagerRef departmentManager(Long departmentId);
    DepartmentManagerRef departmentManagerByCode(String departmentCode);
    DepartmentManagerRef humanResourcesManager();

    record DepartmentManagerRef(Long departmentId, Long managerEmployeeId) {
    }
}
