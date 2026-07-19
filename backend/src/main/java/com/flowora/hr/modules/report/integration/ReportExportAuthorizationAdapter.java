package com.flowora.hr.modules.report.integration;

import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.report.service.ReportExportAuthorizationException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;

@Component
public class ReportExportAuthorizationAdapter implements ReportExportAuthorizationGateway {
    private final UserIdentityQueryService identities;
    private final DataScopeApplicationService dataScopes;
    private final EmployeeScopeProjectionService employees;

    public ReportExportAuthorizationAdapter(UserIdentityQueryService identities,
                                            DataScopeApplicationService dataScopes,
                                            EmployeeScopeProjectionService employees) {
        this.identities = identities;
        this.dataScopes = dataScopes;
        this.employees = employees;
    }

    @Override
    public List<Long> resolveEmployeeScope(Long requesterId, String permissionCode,
                                           List<Long> requestedEmployeeIds, LocalDateTime effectiveTime,
                                           String requestId) {
        List<Long> requested = validated(requestedEmployeeIds, "导出员工范围不合法");
        UserIdentityQueryService.UserIdentity identity = identity(requesterId);
        DataScopeContext scope = resolve(identity, permissionCode, effectiveTime, requestId);
        if (!scope.allowed()) throw expired();
        return switch (scope.scopeType()) {
            case "ALL", "SALARY_RELATED" -> allEmployees(requested, effectiveTime);
            case "SELF" -> selfEmployees(identity.employeeId(), requested);
            case "DEPARTMENT", "DEPARTMENT_AND_DESCENDANTS" ->
                    departmentEmployees(scope, requested, effectiveTime);
            default -> throw expired();
        };
    }

    @Override
    public List<Long> resolveDepartmentScope(Long requesterId, String permissionCode,
                                             List<Long> requestedDepartmentIds, LocalDateTime effectiveTime,
                                             String requestId) {
        List<Long> requested = validated(requestedDepartmentIds, "导出部门范围不合法");
        UserIdentityQueryService.UserIdentity identity = identity(requesterId);
        DataScopeContext scope = resolve(identity, permissionCode, effectiveTime, requestId);
        if (!scope.allowed()) throw expired();
        if ("ALL".equals(scope.scopeType()) || "SALARY_RELATED".equals(scope.scopeType())) return requested;
        if ("DEPARTMENT".equals(scope.scopeType()) || "DEPARTMENT_AND_DESCENDANTS".equals(scope.scopeType())) {
            if (!scope.departmentIds().containsAll(requested)) throw expired();
            return requested;
        }
        if (!requested.isEmpty()) throw expired();
        return requested;
    }

    private DataScopeContext resolve(UserIdentityQueryService.UserIdentity identity,
                                     String permissionCode, LocalDateTime effectiveTime, String requestId) {
        return dataScopes.resolve(new DataScopeResolveRequest(identity.userId(), identity.employeeId(),
                "REPORT", permissionCode, null, null, effectiveTime, requestId));
    }

    private UserIdentityQueryService.UserIdentity identity(Long requesterId) {
        return identities.findActiveByUserId(requesterId).orElseThrow(this::expired);
    }

    private List<Long> allEmployees(List<Long> requested, LocalDateTime effectiveTime) {
        if (requested.isEmpty()) {
            return employees.findEmployeeIds().stream()
                    .filter(employeeId -> employees.find(employeeId, effectiveTime)
                            .map(EmployeeScopeProjectionService.EmployeeScopeProjection::active).orElse(false))
                    .toList();
        }
        boolean allowed = requested.stream().allMatch(employeeId -> employees.find(employeeId, effectiveTime)
                .map(EmployeeScopeProjectionService.EmployeeScopeProjection::active).orElse(false));
        if (!allowed) throw expired();
        return requested;
    }

    private List<Long> selfEmployees(Long currentEmployeeId, List<Long> requested) {
        if (currentEmployeeId == null || requested.size() != 1 || !requested.contains(currentEmployeeId)) throw expired();
        return requested;
    }

    private List<Long> departmentEmployees(DataScopeContext scope, List<Long> requested,
                                           LocalDateTime effectiveTime) {
        if (requested.isEmpty()) {
            return employees.findEmployeeIds().stream()
                    .filter(employeeId -> employees.find(employeeId, effectiveTime)
                            .filter(EmployeeScopeProjectionService.EmployeeScopeProjection::active)
                            .map(EmployeeScopeProjectionService.EmployeeScopeProjection::departmentId)
                            .filter(scope.departmentIds()::contains).isPresent())
                    .toList();
        }
        boolean allowed = requested.stream().allMatch(employeeId -> employees.find(employeeId, effectiveTime)
                .filter(EmployeeScopeProjectionService.EmployeeScopeProjection::active)
                .map(EmployeeScopeProjectionService.EmployeeScopeProjection::departmentId)
                .filter(scope.departmentIds()::contains).isPresent());
        if (!allowed) throw expired();
        return requested;
    }

    private List<Long> validated(List<Long> values, String message) {
        if (values == null || values.stream().anyMatch(value -> value == null || value <= 0)) {
            throw new ReportExportAuthorizationException(message);
        }
        LinkedHashSet<Long> unique = new LinkedHashSet<>(values);
        if (unique.size() != values.size()) throw new ReportExportAuthorizationException(message);
        return List.copyOf(unique);
    }

    private ReportExportAuthorizationException expired() {
        return new ReportExportAuthorizationException("导出任务创建人的权限或数据范围已失效");
    }
}
