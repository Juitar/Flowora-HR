package com.flowora.hr.modules.employee.service.impl;

import com.flowora.hr.modules.employee.mapper.EmployeeDirectoryMapper;
import com.flowora.hr.modules.employee.service.EmployeeDirectoryService;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import com.flowora.hr.modules.permission.service.RoleUserResolver;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class EmployeeDirectoryServiceImpl implements EmployeeDirectoryService {
    private final EmployeeDirectoryMapper directoryMapper;
    private final UserIdentityQueryService userIdentityQueryService;
    private final OrganizationApprovalQueryService organizations;
    private final RoleUserResolver roleUsers;

    public EmployeeDirectoryServiceImpl(EmployeeDirectoryMapper directoryMapper,
                                        UserIdentityQueryService userIdentityQueryService,
                                        OrganizationApprovalQueryService organizations,
                                        RoleUserResolver roleUsers) {
        this.directoryMapper = directoryMapper;
        this.userIdentityQueryService = userIdentityQueryService;
        this.organizations = organizations;
        this.roleUsers = roleUsers;
    }

    @Override
    public ApprovalCandidate resolveDirectManager(Long employeeId) {
        if (employeeId == null) return null;
        Long managerEmployeeId = directoryMapper.selectDirectManagerEmployeeId(employeeId);
        if (managerEmployeeId != null) return activeCandidate(managerEmployeeId);
        return resolveDefaultDirectManager(directoryMapper.selectCurrentDepartmentId(employeeId));
    }

    @Override
    public ApprovalCandidate resolveDefaultDirectManager(Long departmentId) {
        if (departmentId == null) return null;
        for (OrganizationApprovalQueryService.DepartmentManagerRef department
                : organizations.departmentManagerHierarchy(departmentId)) {
            ApprovalCandidate candidate = activeCandidate(department.managerEmployeeId());
            if (candidate != null) return candidate;
        }
        RoleUserResolver.ResolvedRoleUser ceo = roleUsers.resolveUnique("CEO", "EMP_FLOW", null, LocalDateTime.now());
        return activeCandidate(ceo.employeeId());
    }

    private ApprovalCandidate activeCandidate(Long employeeId) {
        if (employeeId == null) return null;
        return userIdentityQueryService.findActiveByEmployeeId(employeeId)
                .map(identity -> new ApprovalCandidate(identity.userId(), identity.employeeId(),
                        identity.displayName()))
                .orElse(null);
    }
}
