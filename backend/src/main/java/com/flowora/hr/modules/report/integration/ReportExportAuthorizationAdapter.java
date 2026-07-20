package com.flowora.hr.modules.report.integration;

import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.report.service.ReportExportAuthorizationException;
import com.flowora.hr.modules.report.service.ReportHistoricalEmployeePolicy;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ReportExportAuthorizationAdapter implements ReportExportAuthorizationGateway {
    private static final int EMPLOYEE_QUERY_CHUNK_SIZE = 500;
    private static final Set<String> EMPLOYEE_FIELDS = Set.of(
            "employeeNo", "name", "departmentId", "employmentStatus", "entryDate", "version");

    private final UserIdentityQueryService identities;
    private final DataScopeApplicationService dataScopes;
    private final EmployeeScopeProjectionService employees;
    private final ReportEmployeeDimensionGateway employeeDimensions;

    public ReportExportAuthorizationAdapter(UserIdentityQueryService identities,
                                            DataScopeApplicationService dataScopes,
                                            EmployeeScopeProjectionService employees,
                                            ReportEmployeeDimensionGateway employeeDimensions) {
        this.identities = identities;
        this.dataScopes = dataScopes;
        this.employees = employees;
        this.employeeDimensions = employeeDimensions;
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
            case "ALL", "SALARY_RELATED" -> allEmployees(requested, effectiveTime, requesterId);
            case "SELF" -> selfEmployees(identity.employeeId(), requested, effectiveTime, requesterId);
            case "DEPARTMENT", "DEPARTMENT_AND_DESCENDANTS" ->
                    departmentEmployees(scope, requested, effectiveTime, requesterId);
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

    private List<Long> allEmployees(List<Long> requested, LocalDateTime effectiveTime, Long requesterId) {
        List<Long> candidates = requested.isEmpty() ? employees.findEmployeeIds() : requested;
        Map<Long, ReportEmployeeDimensionSource> eligible = eligibleEmployees(
                candidates, effectiveTime, requesterId);
        if (!requested.isEmpty() && eligible.size() != requested.size()) throw expired();
        return new ArrayList<>(eligible.keySet());
    }

    private List<Long> selfEmployees(Long currentEmployeeId, List<Long> requested,
                                     LocalDateTime effectiveTime, Long requesterId) {
        if (currentEmployeeId == null || requested.size() != 1 || !requested.contains(currentEmployeeId)) throw expired();
        if (eligibleEmployees(requested, effectiveTime, requesterId).size() != 1) throw expired();
        return requested;
    }

    private List<Long> departmentEmployees(DataScopeContext scope, List<Long> requested,
                                           LocalDateTime effectiveTime, Long requesterId) {
        List<Long> candidates = requested.isEmpty() ? employees.findEmployeeIds() : requested;
        Map<Long, ReportEmployeeDimensionSource> eligible = eligibleEmployees(
                candidates, effectiveTime, requesterId);
        List<Long> result = eligible.values().stream()
                .filter(source -> scope.departmentIds().contains(source.departmentId()))
                .map(ReportEmployeeDimensionSource::employeeId).toList();
        if (!requested.isEmpty() && result.size() != requested.size()) throw expired();
        return result;
    }

    private Map<Long, ReportEmployeeDimensionSource> eligibleEmployees(
            List<Long> employeeIds, LocalDateTime effectiveTime, Long requesterId) {
        if (effectiveTime == null) throw expired();
        Map<Long, ReportEmployeeDimensionSource> result = new LinkedHashMap<>();
        Set<Long> requested = new LinkedHashSet<>(employeeIds);
        for (int start = 0; start < employeeIds.size(); start += EMPLOYEE_QUERY_CHUNK_SIZE) {
            List<Long> chunk = employeeIds.subList(start, Math.min(start + EMPLOYEE_QUERY_CHUNK_SIZE,
                    employeeIds.size()));
            List<ReportEmployeeDimensionSource> sources = employeeDimensions.query(
                    new ReportEmployeeDimensionQuery(chunk, EMPLOYEE_FIELDS, effectiveTime, requesterId));
            for (ReportEmployeeDimensionSource source
                    : sources == null ? List.<ReportEmployeeDimensionSource>of() : sources) {
                if (source == null || !requested.contains(source.employeeId())
                        || result.containsKey(source.employeeId())) throw expired();
                if (ReportHistoricalEmployeePolicy.eligibleAt(source, effectiveTime)) {
                    result.put(source.employeeId(), source);
                }
            }
        }
        return result;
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
