package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService.EmployeeScopeProjection;
import com.flowora.hr.modules.organization.service.OrganizationScopeProjectionService;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.model.PermissionErrorCode;
import com.flowora.hr.modules.permission.entity.SysRole;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.Comparator;
import java.util.List;

@Service
public class DataScopeApplicationServiceImpl implements DataScopeApplicationService {
    private final PermissionApplicationService permissions;
    private final EmployeeScopeProjectionService employees;
    private final OrganizationScopeProjectionService organizationScopes;
    private final SysRoleMapper roleMapper;

    public DataScopeApplicationServiceImpl(PermissionApplicationService permissions,
                                           EmployeeScopeProjectionService employees,
                                           OrganizationScopeProjectionService organizationScopes,
                                           SysRoleMapper roleMapper) {
        this.permissions = permissions;
        this.employees = employees;
        this.organizationScopes = organizationScopes;
        this.roleMapper = roleMapper;
    }

    @Override
    public DataScopeContext resolve(DataScopeResolveRequest request) {
        validate(request);
        PermissionContext permission = permissions.getPermissionContext(request.userId());
        if (!request.employeeId().equals(permission.employeeId())) {
            throw new BusinessException(PermissionErrorCode.FORBIDDEN,
                    "数据范围身份与账号绑定关系不一致", HttpStatus.FORBIDDEN);
        }
        if (!permission.hasPermission(request.permissionCode())) {
            return denied(permission.permissionVersion(), "PERMISSION_DENIED");
        }
        LocalDateTime at = request.effectiveTime() == null ? LocalDateTime.now() : request.effectiveTime();
        String effectiveScope = effectiveScope(request.userId(), request.permissionCode());
        return switch (effectiveScope) {
            case "ALL_PLATFORM", "ALL_EMPLOYEE" ->
                    new DataScopeContext(true, "ALL", Set.of(), Set.of(),
                            permission.permissionVersion(), null);
            case "SALARY_RELATED" -> salaryScope(request, permission);
            case "DEPT_AND_CHILD", "DEPT_ONLY" -> departmentScope(
                    request, permission, effectiveScope, at);
            case "SELF" -> selfScope(request, permission);
            default -> denied(permission.permissionVersion(), "SCOPE_UNSUPPORTED");
        };
    }

    private DataScopeContext departmentScope(DataScopeResolveRequest request,
                                             PermissionContext permission,
                                             String effectiveScope,
                                             LocalDateTime at) {
        EmployeeScopeProjection current = employee(request.employeeId(), at);
        if (current == null || current.departmentId() == null) {
            return denied(permission.permissionVersion(), "CURRENT_EMPLOYEE_OR_DEPARTMENT_MISSING");
        }
        Set<Long> roots = Set.of(current.departmentId());
        Set<Long> departments = "DEPT_AND_CHILD".equals(effectiveScope)
                ? organizationScopes.descendantDepartmentIds(current.departmentId(), at) : roots;
        Long targetDepartment = request.targetDepartmentId();
        if (targetDepartment == null && request.targetEmployeeId() != null) {
            EmployeeScopeProjection target = employee(request.targetEmployeeId(), at);
            targetDepartment = target == null ? null : target.departmentId();
            if (targetDepartment == null) {
                return denied(permission.permissionVersion(), "TARGET_EMPLOYEE_MISSING");
            }
        }
        boolean allowed = targetDepartment == null || departments.contains(targetDepartment);
        return new DataScopeContext(allowed,
                "DEPT_AND_CHILD".equals(effectiveScope)
                        ? "DEPARTMENT_AND_DESCENDANTS" : "DEPARTMENT",
                roots, departments, permission.permissionVersion(), allowed ? null : "OUT_OF_SCOPE");
    }

    private DataScopeContext selfScope(DataScopeResolveRequest request, PermissionContext permission) {
        boolean allowed = request.targetEmployeeId() == null
                || request.targetEmployeeId().equals(request.employeeId());
        if (request.targetDepartmentId() != null) allowed = false;
        return new DataScopeContext(allowed, "SELF", Set.of(), Set.of(),
                permission.permissionVersion(), allowed ? null : "OUT_OF_SCOPE");
    }

    private DataScopeContext salaryScope(DataScopeResolveRequest request, PermissionContext permission) {
        boolean allowed = "SALARY".equalsIgnoreCase(request.moduleCode())
                || "REPORT".equalsIgnoreCase(request.moduleCode())
                && request.permissionCode().startsWith("report:");
        return new DataScopeContext(allowed, allowed ? "SALARY_RELATED" : "NONE", Set.of(), Set.of(),
                permission.permissionVersion(), allowed ? null : "OUT_OF_SCOPE");
    }

    private EmployeeScopeProjection employee(Long employeeId, LocalDateTime at) {
        return employees.find(employeeId, at).filter(EmployeeScopeProjection::active).orElse(null);
    }

    private DataScopeContext denied(int version, String reason) {
        return new DataScopeContext(false, "NONE", Set.of(), Set.of(), version, reason);
    }

    private String effectiveScope(Long userId, String permissionCode) {
        List<String> precedence = List.of("ALL_PLATFORM", "ALL_EMPLOYEE", "SALARY_RELATED",
                "DEPT_AND_CHILD", "DEPT_ONLY", "SELF");
        return roleMapper.selectEnabledByUserIdAndPermissionCode(userId, permissionCode).stream()
                .map(SysRole::getDataScope)
                .min(Comparator.comparingInt(scope -> {
                    int index = precedence.indexOf(scope);
                    return index < 0 ? Integer.MAX_VALUE : index;
                })).orElse("NONE");
    }

    private void validate(DataScopeResolveRequest request) {
        if (request == null || request.userId() == null || request.employeeId() == null
                || blank(request.moduleCode()) || blank(request.permissionCode()) || blank(request.requestId())) {
            throw new BusinessException(PermissionErrorCode.FORBIDDEN,
                    "数据范围解析参数不合法", HttpStatus.BAD_REQUEST);
        }
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
