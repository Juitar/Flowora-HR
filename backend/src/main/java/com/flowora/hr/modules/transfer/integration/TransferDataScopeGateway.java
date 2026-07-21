package com.flowora.hr.modules.transfer.integration;

import java.util.Set;

public interface TransferDataScopeGateway {
    boolean allowed(String permissionCode, Long employeeId, Set<Long> relatedDepartmentIds);
}
