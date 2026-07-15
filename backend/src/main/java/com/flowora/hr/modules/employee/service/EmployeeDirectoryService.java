package com.flowora.hr.modules.employee.service;

public interface EmployeeDirectoryService {
    ApprovalCandidate resolveDirectManager(Long employeeId);

    record ApprovalCandidate(Long userId, Long employeeId, String displayName) {
    }
}
