package com.flowora.hr.modules.organization.service;

import com.flowora.hr.modules.organization.vo.EmployeeCurrentRelationVO;

public interface OrganizationEmployeeRelationQueryService {
    EmployeeCurrentRelationVO current(Long employeeId);
}
