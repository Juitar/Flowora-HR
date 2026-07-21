package com.flowora.hr.modules.employee.service.impl;

import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.mapper.EmployeeDirectoryMapper;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import com.flowora.hr.modules.permission.service.RoleUserResolver;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EmployeeDirectoryServiceImplTests {
    private final EmployeeDirectoryMapper directoryMapper = mock(EmployeeDirectoryMapper.class);
    private final UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
    private final OrganizationApprovalQueryService organizations = mock(OrganizationApprovalQueryService.class);
    private final RoleUserResolver roleUsers = mock(RoleUserResolver.class);
    private final EmployeeDirectoryServiceImpl service =
            new EmployeeDirectoryServiceImpl(directoryMapper, identities, organizations, roleUsers);

    @Test
    void resolvesManagerRelationshipAndAccountThroughSeparateModuleContracts() {
        when(directoryMapper.selectDirectManagerEmployeeId(100L)).thenReturn(200L);
        when(identities.findActiveByEmployeeId(200L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(20L, 200L, "直属上级")));

        var candidate = service.resolveDirectManager(100L);

        assertThat(candidate).isNotNull();
        assertThat(candidate.userId()).isEqualTo(20L);
        assertThat(candidate.employeeId()).isEqualTo(200L);
        assertThat(candidate.displayName()).isEqualTo("直属上级");
    }

    @Test
    void fallsBackToDepartmentManagerWhenEmployeeHasNoManagerRelationship() {
        when(directoryMapper.selectDirectManagerEmployeeId(100L)).thenReturn(null);
        when(directoryMapper.selectCurrentDepartmentId(100L)).thenReturn(10L);
        when(organizations.departmentManagerHierarchy(10L)).thenReturn(List.of(
                new OrganizationApprovalQueryService.DepartmentManagerRef(10L, 200L)));
        when(identities.findActiveByEmployeeId(200L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(20L, 200L, "部门负责人")));

        assertThat(service.resolveDirectManager(100L).employeeId()).isEqualTo(200L);
    }

    @Test
    void ignoresNullEmployeeWithoutAccessingEitherModule() {
        assertThat(service.resolveDirectManager(null)).isNull();
        verifyNoInteractions(directoryMapper, identities);
    }

    @Test
    void fallsBackToActiveCeoWhenNoDepartmentManagerIsAvailable() {
        when(organizations.departmentManagerHierarchy(10L)).thenReturn(List.of(
                new OrganizationApprovalQueryService.DepartmentManagerRef(10L, null),
                new OrganizationApprovalQueryService.DepartmentManagerRef(1L, 100L)));
        when(roleUsers.resolveUnique(org.mockito.ArgumentMatchers.eq("CEO"), org.mockito.ArgumentMatchers.eq("EMP_FLOW"),
                org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any(LocalDateTime.class)))
                .thenReturn(new RoleUserResolver.ResolvedRoleUser(30L, 300L, "CEO"));
        when(identities.findActiveByEmployeeId(300L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(30L, 300L, "CEO")));

        assertThat(service.resolveDefaultDirectManager(10L).employeeId()).isEqualTo(300L);
    }
}
