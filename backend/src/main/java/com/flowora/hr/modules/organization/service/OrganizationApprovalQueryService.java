package com.flowora.hr.modules.organization.service;

import java.util.List;

public interface OrganizationApprovalQueryService {
    DepartmentManagerRef departmentManager(Long departmentId);
    DepartmentManagerRef departmentManagerByCode(String departmentCode);
    /**
     * Returns the requested department followed by each ancestor, nearest first.
     * The caller remains responsible for verifying that a manager has an active account.
     */
    List<DepartmentManagerRef> departmentManagerHierarchy(Long departmentId);

    DepartmentManagerRef humanResourcesManager();

    /**
     * Returns the requested department followed by each ancestor, nearest first.
     * The caller remains responsible for verifying that a manager has an active account.
     */
    List<DepartmentManagerRef> departmentManagerHierarchy(Long departmentId);

    record DepartmentManagerRef(Long departmentId, Long managerEmployeeId) {
    }
}
