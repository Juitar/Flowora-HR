package com.flowora.hr.modules.permission.integration;

import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.transfer.integration.TransferDataScopeGateway;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Set;

@Component
public class PermissionTransferDataScopeGateway implements TransferDataScopeGateway {
    private final CurrentUserProvider currentUsers;
    private final DataScopeApplicationService dataScopes;

    public PermissionTransferDataScopeGateway(CurrentUserProvider currentUsers,
                                              DataScopeApplicationService dataScopes) {
        this.currentUsers = currentUsers;
        this.dataScopes = dataScopes;
    }

    @Override
    public boolean allowed(String permissionCode, Long employeeId, Set<Long> relatedDepartmentIds) {
        var current = currentUsers.currentUser();
        if (employeeId != null && resolve(current.userId(), current.employeeId(), permissionCode,
                null, employeeId).allowed()) return true;
        Set<Long> departments = relatedDepartmentIds == null ? Set.of() : relatedDepartmentIds;
        return departments.stream().filter(Objects::nonNull).anyMatch(departmentId ->
                resolve(current.userId(), current.employeeId(), permissionCode, departmentId, null).allowed());
    }

    private com.flowora.hr.modules.permission.model.DataScopeContext resolve(
            Long userId, Long currentEmployeeId, String permissionCode,
            Long targetDepartmentId, Long targetEmployeeId) {
        return dataScopes.resolve(new DataScopeResolveRequest(
                userId, currentEmployeeId, "EMP_FLOW", permissionCode,
                targetDepartmentId, targetEmployeeId, null,
                "scope-transfer-" + userId + "-" + Objects.toString(targetDepartmentId, "none")
                        + "-" + Objects.toString(targetEmployeeId, "none")));
    }
}
