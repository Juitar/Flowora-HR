package com.flowora.hr.modules.salary.integration;

import java.util.List;

public interface SalaryCurrentUserGateway {
    Long currentUserId();

    Long currentEmployeeId();

    List<Long> resolveEmployeeScope(String permissionCode, List<Long> requestedEmployeeIds);

    boolean canAccessBatch(String permissionCode, Long batchId);
}
