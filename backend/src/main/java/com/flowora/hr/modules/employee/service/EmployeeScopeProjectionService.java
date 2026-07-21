package com.flowora.hr.modules.employee.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface EmployeeScopeProjectionService {
    Optional<EmployeeScopeProjection> find(Long employeeId, LocalDateTime effectiveTime);

    List<Long> findActiveEmployeeIds(Set<Long> departmentIds);

    List<Long> findEmployeeIds();

    record EmployeeScopeProjection(Long employeeId, Long departmentId, String employmentStatus) {
        public boolean active() {
            return "PROBATION".equals(employmentStatus)
                    || "REGULAR".equals(employmentStatus)
                    || "PENDING_LEAVE".equals(employmentStatus);
        }
    }
}
