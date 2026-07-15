package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.model.BuiltInRole;
import com.flowora.hr.modules.permission.model.PermissionErrorCode;
import com.flowora.hr.modules.permission.service.RoleUserResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class RoleUserResolverImpl implements RoleUserResolver {
    private final SysRoleMapper roleMapper;
    private final UserIdentityQueryService identities;
    private final EmployeeQueryService employees;

    public RoleUserResolverImpl(SysRoleMapper roleMapper,
                                UserIdentityQueryService identities,
                                EmployeeQueryService employees) {
        this.roleMapper = roleMapper;
        this.identities = identities;
        this.employees = employees;
    }

    @Override
    public ResolvedRoleUser resolveUnique(String roleCode, String businessModule,
                                          Long departmentId, LocalDateTime effectiveTime) {
        if (!BuiltInRole.isValid(roleCode) || businessModule == null || businessModule.isBlank()) {
            throw new BusinessException(PermissionErrorCode.INVALID_ROLE,
                    "审批角色解析参数不合法", HttpStatus.BAD_REQUEST);
        }
        if (BuiltInRole.DEPARTMENT_MANAGER.name().equals(roleCode) && departmentId == null) {
            throw new BusinessException(PermissionErrorCode.INVALID_ROLE,
                    "部门主管角色解析必须提供部门", HttpStatus.BAD_REQUEST);
        }
        Map<Long, UserIdentityQueryService.UserIdentity> activeAccounts = new LinkedHashMap<>();
        roleMapper.selectUserIdsByEnabledRoleCode(roleCode).stream()
                .map(identities::findActiveByUserId)
                .flatMap(java.util.Optional::stream)
                .filter(identity -> identity.employeeId() != null)
                .forEach(identity -> activeAccounts.put(identity.employeeId(), identity));
        Map<Long, EmployeeSummary> summaries = activeAccounts.isEmpty() ? Map.of()
                : employees.batchSummaries(Set.copyOf(activeAccounts.keySet()),
                effectiveTime == null ? LocalDateTime.now() : effectiveTime);
        var candidates = activeAccounts.entrySet().stream()
                .filter(entry -> {
                    EmployeeSummary summary = summaries.get(entry.getKey());
                    return summary != null && summary.activeForOrganization()
                            && (!BuiltInRole.DEPARTMENT_MANAGER.name().equals(roleCode)
                            || Objects.equals(summary.departmentId(), departmentId));
                })
                .map(Map.Entry::getValue)
                .toList();
        if (candidates.isEmpty()) {
            throw new BusinessException(PermissionErrorCode.ROLE_USER_NOT_FOUND,
                    "审批角色没有唯一有效用户：" + roleCode, HttpStatus.CONFLICT);
        }
        if (candidates.size() > 1) {
            throw new BusinessException(PermissionErrorCode.ROLE_USER_AMBIGUOUS,
                    "审批角色存在多个有效用户：" + roleCode, HttpStatus.CONFLICT);
        }
        var candidate = candidates.getFirst();
        return new ResolvedRoleUser(candidate.userId(), candidate.employeeId(), candidate.displayName());
    }
}
