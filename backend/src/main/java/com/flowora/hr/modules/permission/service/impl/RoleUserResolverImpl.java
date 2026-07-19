package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.model.BuiltInRole;
import com.flowora.hr.modules.permission.model.PermissionErrorCode;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.permission.service.RoleUserResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class RoleUserResolverImpl implements RoleUserResolver {
    private final SysRoleMapper roleMapper;
    private final UserIdentityQueryService identities;
    private final EmployeeScopeProjectionService employees;
    private final DataScopeApplicationService dataScopes;

    public RoleUserResolverImpl(SysRoleMapper roleMapper,
                                UserIdentityQueryService identities,
                                EmployeeScopeProjectionService employees,
                                DataScopeApplicationService dataScopes) {
        this.roleMapper = roleMapper;
        this.identities = identities;
        this.employees = employees;
        this.dataScopes = dataScopes;
    }

    @Override
    public List<ResolvedRoleUser> resolveCandidates(String roleCode, String businessModule,
                                                    Long targetDepartmentId, Long targetEmployeeId,
                                                    String permissionCode, LocalDateTime effectiveTime) {
        validate(roleCode, businessModule, targetDepartmentId, permissionCode);
        Map<Long, UserIdentityQueryService.UserIdentity> activeAccounts = new LinkedHashMap<>();
        roleMapper.selectUserIdsByEnabledRoleCode(roleCode).stream()
                .map(identities::findActiveByUserId)
                .flatMap(java.util.Optional::stream)
                .filter(identity -> identity.employeeId() != null)
                .forEach(identity -> activeAccounts.put(identity.employeeId(), identity));
        LocalDateTime at = effectiveTime == null ? LocalDateTime.now() : effectiveTime;
        List<ResolvedRoleUser> candidates = activeAccounts.entrySet().stream()
                .filter(entry -> {
                    var summary = employees.find(entry.getKey(), at).orElse(null);
                    return summary != null && summary.active()
                            && (!BuiltInRole.DEPARTMENT_MANAGER.name().equals(roleCode)
                            || Objects.equals(summary.departmentId(), targetDepartmentId));
                })
                .map(Map.Entry::getValue)
                .map(identity -> scoped(identity, businessModule, targetDepartmentId,
                        targetEmployeeId, permissionCode, at, roleCode))
                .filter(Objects::nonNull)
                .toList();
        if (candidates.isEmpty()) {
            throw new BusinessException(PermissionErrorCode.ROLE_USER_NOT_FOUND,
                    "Approval role has no active user within data scope: " + roleCode,
                    HttpStatus.UNPROCESSABLE_ENTITY);
        }
        return candidates;
    }

    @Override
    public ResolvedRoleUser resolveUnique(String roleCode, String businessModule,
                                          Long departmentId, LocalDateTime effectiveTime) {
        List<ResolvedRoleUser> candidates = resolveCandidates(roleCode, businessModule,
                departmentId, null, "process:task:approve", effectiveTime);
        if (candidates.size() > 1) {
            throw new BusinessException(PermissionErrorCode.ROLE_USER_AMBIGUOUS,
                    "Approval role has multiple active users: " + roleCode,
                    HttpStatus.UNPROCESSABLE_ENTITY);
        }
        return candidates.getFirst();
    }

    private ResolvedRoleUser scoped(UserIdentityQueryService.UserIdentity identity,
                                    String businessModule, Long targetDepartmentId,
                                    Long targetEmployeeId, String permissionCode,
                                    LocalDateTime at, String roleCode) {
        var scope = dataScopes.resolve(new DataScopeResolveRequest(
                identity.userId(), identity.employeeId(), businessModule, permissionCode,
                targetDepartmentId, targetEmployeeId, at,
                "role-routing:" + roleCode + ":" + identity.userId() + ":" + at));
        return scope != null && scope.allowed()
                ? new ResolvedRoleUser(identity.userId(), identity.employeeId(), identity.displayName(),
                scope.scopeType(), scope.dataVersion())
                : null;
    }

    private void validate(String roleCode, String businessModule,
                          Long departmentId, String permissionCode) {
        if (!BuiltInRole.isValid(roleCode) || businessModule == null || businessModule.isBlank()
                || permissionCode == null || permissionCode.isBlank()) {
            throw new BusinessException(PermissionErrorCode.INVALID_ROLE,
                    "Invalid approval role routing arguments", HttpStatus.BAD_REQUEST);
        }
        if (BuiltInRole.DEPARTMENT_MANAGER.name().equals(roleCode) && departmentId == null) {
            throw new BusinessException(PermissionErrorCode.INVALID_ROLE,
                    "Department manager routing requires a department", HttpStatus.BAD_REQUEST);
        }
    }
}
