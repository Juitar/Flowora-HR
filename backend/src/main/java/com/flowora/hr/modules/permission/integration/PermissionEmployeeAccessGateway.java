package com.flowora.hr.modules.permission.integration;

import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.employee.integration.EmployeeAccessContext;
import com.flowora.hr.modules.employee.integration.EmployeeAccessGateway;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.FieldDecision;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.permission.service.FieldPermissionService;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class PermissionEmployeeAccessGateway implements EmployeeAccessGateway {
    private static final Set<String> FIELDS = Set.of(
            "employeeNo", "name", "gender", "phone", "email", "idCard", "birthday",
            "registeredAddress", "currentAddress", "emergencyContact", "emergencyPhone",
            "departmentId", "positionId", "jobLevel", "directReportId", "workLocation",
            "contractType", "contractExpireDate", "probationRatio", "salaryAccountId",
            "baseSalary", "positionAllowance", "performanceBase", "bankAccount", "bankName");

    private final CurrentUserProvider currentUsers;
    private final DataScopeApplicationService dataScopes;
    private final FieldPermissionService fieldPermissions;

    public PermissionEmployeeAccessGateway(CurrentUserProvider currentUsers,
                                           DataScopeApplicationService dataScopes,
                                           FieldPermissionService fieldPermissions) {
        this.currentUsers = currentUsers;
        this.dataScopes = dataScopes;
        this.fieldPermissions = fieldPermissions;
    }

    @Override
    public EmployeeAccessContext resolve(String permissionCode, Long targetEmployeeId) {
        var current = currentUsers.currentUser();
        var scope = dataScopes.resolve(new DataScopeResolveRequest(
                current.userId(), current.employeeId(), "EMPLOYEE", permissionCode,
                null, targetEmployeeId, null, "scope-employee-" + UUID.randomUUID()));
        boolean self = "SELF".equals(scope.scopeType())
                || (targetEmployeeId != null && targetEmployeeId.equals(current.employeeId()));
        Map<String, FieldDecision> fields = fieldPermissions
                .decideFields(current.userId(), self ? "employee.detail.self" : "employee.detail", FIELDS)
                .decisions();
        Set<String> viewable = fields.entrySet().stream()
                .filter(entry -> !"HIDDEN".equals(entry.getValue().action()))
                .map(Map.Entry::getKey).collect(Collectors.toUnmodifiableSet());
        Set<String> editable = fields.entrySet().stream()
                .filter(entry -> "EDITABLE".equals(entry.getValue().action()))
                .map(Map.Entry::getKey).collect(Collectors.toUnmodifiableSet());
        return new EmployeeAccessContext(scope.allowed(), "ALL".equals(scope.scopeType()),
                "SELF".equals(scope.scopeType()) ? current.employeeId() : null,
                scope.departmentIds(), viewable, editable,
                current.hasAuthority("emp:sensitive:view"), current.hasAuthority("emp:sensitive:edit"),
                current.userId());
    }
}
