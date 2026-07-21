package com.flowora.hr.integration.security;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.attendance.integration.AttendanceCurrentUserGateway;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.model.PermissionErrorCode;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.report.dto.ReportDataQualityScope;
import com.flowora.hr.modules.report.integration.ReportCurrentUserGateway;
import com.flowora.hr.modules.report.service.ReportDataQualityQueryService;
import com.flowora.hr.modules.report.service.ReportExportQueryService;
import com.flowora.hr.modules.salary.integration.SalaryCurrentUserGateway;
import com.flowora.hr.modules.salary.service.SalaryBatchScopeQueryService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
public class BusinessCurrentUserDataScopeAdapter implements AttendanceCurrentUserGateway,
        SalaryCurrentUserGateway, ReportCurrentUserGateway {
    private static final Set<String> QUALITY_DOMAINS =
            Set.of("EMPLOYEE", "ATTENDANCE", "SALARY", "REPORT");

    private final CurrentUserProvider currentUsers;
    private final DataScopeApplicationService dataScopes;
    private final EmployeeScopeProjectionService employees;
    private final SalaryBatchScopeQueryService salaryBatches;
    private final ReportExportQueryService reportExports;
    private final ReportDataQualityQueryService qualityIssues;

    public BusinessCurrentUserDataScopeAdapter(CurrentUserProvider currentUsers,
                                               DataScopeApplicationService dataScopes,
                                               EmployeeScopeProjectionService employees,
                                               SalaryBatchScopeQueryService salaryBatches,
                                               ReportExportQueryService reportExports,
                                               ReportDataQualityQueryService qualityIssues) {
        this.currentUsers = currentUsers;
        this.dataScopes = dataScopes;
        this.employees = employees;
        this.salaryBatches = salaryBatches;
        this.reportExports = reportExports;
        this.qualityIssues = qualityIssues;
    }

    @Override
    public Long currentUserId() {
        return current().userId();
    }

    @Override
    public Long currentEmployeeId() {
        CurrentUser current = current();
        if (current.employeeId() == null) throw forbidden("当前账号未绑定员工档案");
        return current.employeeId();
    }

    @Override
    public List<Long> resolveEmployeeScope(String permissionCode, List<Long> requestedEmployeeIds) {
        List<Long> requested = validateIds(requestedEmployeeIds, "员工范围不合法");
        DataScopeContext scope = resolve(module(permissionCode), permissionCode, null, null);
        if (!scope.allowed()) throw forbidden("无权访问该员工范围");
        return switch (scope.scopeType()) {
            case "ALL", "SALARY_RELATED" -> requested.isEmpty() ? employees.findEmployeeIds() : requested;
            case "SELF" -> selfEmployees(requested);
            case "DEPARTMENT", "DEPARTMENT_AND_DESCENDANTS" -> departmentEmployees(requested, scope);
            default -> throw forbidden("无权访问该员工范围");
        };
    }

    @Override
    public List<Long> resolveDepartmentScope(String permissionCode, List<Long> requestedDepartmentIds) {
        List<Long> requested = validateIds(requestedDepartmentIds, "部门范围不合法");
        DataScopeContext scope = resolve(module(permissionCode), permissionCode, null, null);
        if (!scope.allowed()) throw forbidden("无权访问该部门范围");
        return switch (scope.scopeType()) {
            case "ALL", "SALARY_RELATED" -> requested;
            case "DEPARTMENT", "DEPARTMENT_AND_DESCENDANTS" -> {
                if (requested.isEmpty()) yield scope.departmentIds().stream().sorted().toList();
                if (!scope.departmentIds().containsAll(requested)) throw forbidden("无权访问该部门范围");
                yield requested;
            }
            default -> throw forbidden("无权访问该部门范围");
        };
    }

    @Override
    public boolean canAccessBatch(String permissionCode, Long batchId) {
        List<Long> employeeIds = salaryBatches.employeeIds(batchId);
        if (employeeIds.isEmpty()) return false;
        try {
            return new LinkedHashSet<>(resolveEmployeeScope(permissionCode, employeeIds))
                    .equals(new LinkedHashSet<>(employeeIds));
        } catch (BusinessException exception) {
            return false;
        }
    }

    @Override
    public List<String> resolveDataQualityDomains(List<String> requestedDomains) {
        List<String> requested = requestedDomains == null ? List.of() : requestedDomains.stream()
                .map(value -> value == null ? "" : value.trim().toUpperCase())
                .distinct().toList();
        if (!QUALITY_DOMAINS.containsAll(requested)) throw forbidden("数据质量域不合法");
        DataScopeContext scope = resolve("REPORT", "report:data-quality:view", null, null);
        if (!scope.allowed()) throw forbidden("无权访问数据质量问题");
        Set<String> allowed = "SALARY_RELATED".equals(scope.scopeType())
                ? Set.of("SALARY") : QUALITY_DOMAINS;
        return (requested.isEmpty() ? allowed.stream() : requested.stream().filter(allowed::contains))
                .sorted().toList();
    }

    @Override
    public boolean canAccessExportTask(Long taskId) {
        return reportExports.isOwnedBy(taskId, currentUserId());
    }

    @Override
    public boolean canManageQualityIssue(Long issueId) {
        ReportDataQualityScope issue = qualityIssues.scope(issueId).orElse(null);
        if (issue == null || !resolveDataQualityDomains(List.of()).contains(issue.dataDomain())) return false;
        try {
            return resolve("REPORT", "report:data-quality:view",
                    issue.departmentId(), issue.employeeId()).allowed();
        } catch (BusinessException exception) {
            return false;
        }
    }

    private List<Long> selfEmployees(List<Long> requested) {
        Long employeeId = currentEmployeeId();
        if (requested.isEmpty()) return List.of(employeeId);
        if (requested.size() != 1 || !employeeId.equals(requested.getFirst())) {
            throw forbidden("只能访问本人数据");
        }
        return requested;
    }

    private List<Long> departmentEmployees(List<Long> requested, DataScopeContext scope) {
        if (requested.isEmpty()) return employees.findActiveEmployeeIds(scope.departmentIds());
        boolean allowed = requested.stream().allMatch(employeeId -> employees.find(employeeId, null)
                .filter(EmployeeScopeProjectionService.EmployeeScopeProjection::active)
                .map(EmployeeScopeProjectionService.EmployeeScopeProjection::departmentId)
                .filter(scope.departmentIds()::contains)
                .isPresent());
        if (!allowed) throw forbidden("无权访问该员工范围");
        return requested;
    }

    private DataScopeContext resolve(String moduleCode, String permissionCode,
                                     Long targetDepartmentId, Long targetEmployeeId) {
        CurrentUser current = current();
        if (current.employeeId() == null) throw forbidden("当前账号未绑定员工档案");
        return dataScopes.resolve(new DataScopeResolveRequest(
                current.userId(), current.employeeId(), moduleCode, permissionCode,
                targetDepartmentId, targetEmployeeId, null, "scope-business-" + UUID.randomUUID()));
    }

    private String module(String permissionCode) {
        if (permissionCode == null) throw forbidden("权限标识不能为空");
        if (permissionCode.startsWith("att:")) return "ATTENDANCE";
        if (permissionCode.startsWith("salary:")) return "SALARY";
        if (permissionCode.startsWith("report:")) return "REPORT";
        throw forbidden("权限标识不属于业务数据范围");
    }

    private List<Long> validateIds(List<Long> values, String message) {
        if (values == null || values.stream().anyMatch(value -> value == null || value <= 0)) {
            throw new BusinessException(PermissionErrorCode.FORBIDDEN, message, HttpStatus.BAD_REQUEST);
        }
        List<Long> unique = values.stream().distinct().toList();
        if (unique.size() != values.size()) {
            throw new BusinessException(PermissionErrorCode.FORBIDDEN, message, HttpStatus.BAD_REQUEST);
        }
        return unique;
    }

    private CurrentUser current() {
        CurrentUser current = currentUsers.currentUser();
        if (current == null || current.userId() == null) throw forbidden("当前用户上下文不可用");
        return current;
    }

    private BusinessException forbidden(String message) {
        return new BusinessException(PermissionErrorCode.FORBIDDEN, message, HttpStatus.FORBIDDEN);
    }
}
