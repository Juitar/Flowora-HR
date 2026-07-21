package com.flowora.hr.modules.permission.integration;

import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.organization.integration.OrganizationDataScopeGateway;
import com.flowora.hr.modules.organization.integration.ResolvedDataScope;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PermissionOrganizationDataScopeGateway implements OrganizationDataScopeGateway {
    private final CurrentUserProvider currentUsers;
    private final DataScopeApplicationService dataScopes;

    public PermissionOrganizationDataScopeGateway(CurrentUserProvider currentUsers,
                                                  DataScopeApplicationService dataScopes) {
        this.currentUsers = currentUsers;
        this.dataScopes = dataScopes;
    }

    @Override
    public ResolvedDataScope resolve(String permissionCode) {
        var current = currentUsers.currentUser();
        var scope = dataScopes.resolve(new DataScopeResolveRequest(
                current.userId(), current.employeeId(), "ORGANIZATION", permissionCode,
                null, null, null, "scope-org-" + UUID.randomUUID()));
        return new ResolvedDataScope(scope.allowed() && "ALL".equals(scope.scopeType()),
                scope.allowed() && "SELF".equals(scope.scopeType()), scope.departmentIds());
    }
}
