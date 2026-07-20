package com.flowora.hr.modules.organization.integration;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.List;
import com.flowora.hr.modules.organization.vo.EmployeeDepartmentMergeResult;

public interface EmployeeOrganizationGateway {
    Map<Long, EmployeeSummary> batchSummaries(Collection<Long> employeeIds, LocalDateTime effectiveTime);

    void validateActiveManager(Long employeeId, LocalDateTime effectiveTime);

    default List<DepartmentEmployeeMember> activeDepartmentMembers(Long departmentId, LocalDateTime effectiveTime) {
        throw new UnsupportedOperationException("Department manager candidates are not available");
    }

    default void validateActiveDepartmentMember(Long employeeId, Long departmentId, LocalDateTime effectiveTime) {
        validateActiveManager(employeeId, effectiveTime);
    }

    long countActivePositionReferences(Long positionId);

    int reassignDepartmentForMerge(Long sourceDepartmentId, Long targetDepartmentId,
                                   Collection<Long> employeeIds, LocalDateTime effectiveTime, String requestId);

    /**
     * Reassigns the department and the explicitly selected target position atomically in the employee module.
     * The legacy overload remains for backwards compatibility with existing integrations.
     */
    default int reassignDepartmentForMerge(Long sourceDepartmentId, Long targetDepartmentId,
                                           Map<Long, Long> employeePositionMappings,
                                           LocalDateTime effectiveTime, String requestId) {
        return reassignDepartmentForMerge(sourceDepartmentId, targetDepartmentId,
                employeePositionMappings.keySet(), effectiveTime, requestId);
    }

    default EmployeeDepartmentMergeResult reassignDepartmentForMergeResult(Long sourceDepartmentId,
            Long targetDepartmentId, Collection<Long> employeeIds, LocalDateTime effectiveTime, String requestId) {
        return new EmployeeDepartmentMergeResult(reassignDepartmentForMerge(sourceDepartmentId, targetDepartmentId,
                employeeIds, effectiveTime, requestId), false);
    }
}
