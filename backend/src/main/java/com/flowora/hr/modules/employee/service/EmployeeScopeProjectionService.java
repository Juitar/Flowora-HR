package com.flowora.hr.modules.employee.service;

import java.time.LocalDateTime;
import java.util.Optional;

public interface EmployeeScopeProjectionService {
    Optional<EmployeeScopeProjection> find(Long employeeId, LocalDateTime effectiveTime);

    record EmployeeScopeProjection(Long employeeId, Long departmentId, String employmentStatus) {
        public boolean active() {
            return "PROBATION".equals(employmentStatus)
                    || "REGULAR".equals(employmentStatus)
                    || "PENDING_LEAVE".equals(employmentStatus);
        }
    }
}
