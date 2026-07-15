package com.flowora.hr.modules.organization.service;

import com.flowora.hr.modules.organization.dto.EmployeeRelationChangeCommand;
import com.flowora.hr.modules.organization.vo.EmployeeRelationChangeResult;

public interface OrganizationEmployeeRelationApplicationService {
    EmployeeRelationChangeResult applyChange(EmployeeRelationChangeCommand command);
}
