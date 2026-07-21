package com.flowora.hr.modules.organization.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.List;

public class UnavailableEmployeeOrganizationGateway implements EmployeeOrganizationGateway {
    @Override
    public Map<Long, EmployeeSummary> batchSummaries(Collection<Long> employeeIds, LocalDateTime effectiveTime) {
        if (employeeIds.isEmpty()) {
            return Map.of();
        }
        throw unavailable();
    }

    @Override
    public void validateActiveManager(Long employeeId, LocalDateTime effectiveTime) {
        throw unavailable();
    }

    @Override
    public List<DepartmentEmployeeMember> activeDepartmentMembers(Long departmentId, LocalDateTime effectiveTime) {
        throw unavailable();
    }

    @Override
    public void validateActiveDepartmentMember(Long employeeId, Long departmentId, LocalDateTime effectiveTime) {
        throw unavailable();
    }

    @Override
    public long countActivePositionReferences(Long positionId) {
        throw unavailable();
    }

    @Override
    public int reassignDepartmentForMerge(Long sourceDepartmentId, Long targetDepartmentId,
                                          Collection<Long> employeeIds, LocalDateTime effectiveTime, String requestId) {
        if (employeeIds.isEmpty()) {
            return 0;
        }
        throw unavailable();
    }

    private BusinessException unavailable() {
        return new BusinessException(OrganizationErrorCode.INTEGRATION_UNAVAILABLE, "员工档案服务尚未接入");
    }
}
