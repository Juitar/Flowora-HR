package com.flowora.hr.modules.organization.service;

import java.time.LocalDateTime;
import java.util.Collection;

public interface OrganizationOutboxService {
    void recordChange(String eventType, String organizationVersion, LocalDateTime effectiveTime,
                      Collection<Long> departmentIds, Collection<Long> employeeIds, String requestId, long operatorId);
}
