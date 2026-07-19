package com.flowora.hr.modules.employee.service;

public interface EmployeeDirectoryService {
    ApprovalCandidate resolveDirectManager(Long employeeId);

    /**
     * Resolves the nearest active department manager for a department, falling back to the CEO.
     */
    ApprovalCandidate resolveDefaultDirectManager(Long departmentId);

    record ApprovalCandidate(Long userId, Long employeeId, String displayName) {
    }
}
