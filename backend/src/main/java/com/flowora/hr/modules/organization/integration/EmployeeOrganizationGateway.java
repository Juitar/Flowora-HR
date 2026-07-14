package com.flowora.hr.modules.organization.integration;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;

public interface EmployeeOrganizationGateway {
    Map<Long, EmployeeSummary> batchSummaries(Collection<Long> employeeIds, LocalDateTime effectiveTime);

    void validateActiveManager(Long employeeId, LocalDateTime effectiveTime);

    long countActivePositionReferences(Long positionId);

    int reassignDepartmentForMerge(Long sourceDepartmentId, Long targetDepartmentId,
                                   Collection<Long> employeeIds, LocalDateTime effectiveTime, String requestId);
}
