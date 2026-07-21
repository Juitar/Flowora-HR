package com.flowora.hr.modules.organization.service;

import java.time.LocalDateTime;
import java.util.Set;

public interface OrganizationScopeProjectionService {
    Set<Long> descendantDepartmentIds(Long rootDepartmentId, LocalDateTime effectiveTime);
}
