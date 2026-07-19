package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.EmployeeLifecycleSnapshot;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import com.flowora.hr.modules.permission.service.RoleUserResolver;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JobTransferReportResolverTests {
    private final EmployeeQueryService employees = mock(EmployeeQueryService.class);
    private final OrganizationApprovalQueryService organizations = mock(OrganizationApprovalQueryService.class);
    private final RoleUserResolver roleUsers = mock(RoleUserResolver.class);
    private final JobTransferReportResolver resolver = new JobTransferReportResolver(employees, organizations, roleUsers);

    @Test
    void usesTargetDepartmentManagerWhenDepartmentHasEmployees() {
        when(employees.hasActiveEmployeeInDepartment(20L, 99L)).thenReturn(true);
        when(organizations.departmentManagerHierarchy(20L)).thenReturn(List.of(ref(20L, 200L), ref(10L, 100L)));
        when(employees.lifecycleSnapshot(200L)).thenReturn(employee(200L, "E200", 2));
        summaries(200L, "E200", "目标部门负责人");

        assertThat(resolver.resolve(20L, 99L).employeeId()).isEqualTo(200L);
    }

    @Test
    void usesNearestParentManagerWhenTargetDepartmentIsEmpty() {
        when(employees.hasActiveEmployeeInDepartment(20L, 99L)).thenReturn(false);
        when(organizations.departmentManagerHierarchy(20L)).thenReturn(List.of(ref(20L, 200L), ref(10L, 100L), ref(1L, 1L)));
        when(employees.lifecycleSnapshot(100L)).thenReturn(employee(100L, "E100", 2));
        summaries(100L, "E100", "上级部门负责人");

        assertThat(resolver.resolve(20L, 99L).employeeId()).isEqualTo(100L);
    }

    @Test
    void continuesToCeoWhenIntermediateManagerIsInactive() {
        when(employees.hasActiveEmployeeInDepartment(20L, 99L)).thenReturn(false);
        when(organizations.departmentManagerHierarchy(20L)).thenReturn(List.of(ref(20L, null), ref(10L, 100L), ref(1L, 1L)));
        when(employees.lifecycleSnapshot(100L)).thenReturn(employee(100L, "E100", 3));
        when(employees.lifecycleSnapshot(1L)).thenReturn(employee(1L, "CEO", 2));
        summaries(1L, "CEO", "CEO");

        assertThat(resolver.resolve(20L, 99L).employeeId()).isEqualTo(1L);
    }

    @Test
    void fallsBackToParentManagerWhenTargetDepartmentHasEmployeesButNoManager() {
        when(employees.hasActiveEmployeeInDepartment(20L, 99L)).thenReturn(true);
        when(organizations.departmentManagerHierarchy(20L)).thenReturn(List.of(ref(20L, null), ref(10L, 100L)));
        when(employees.lifecycleSnapshot(100L)).thenReturn(employee(100L, "E100", 2));
        summaries(100L, "E100", "上级部门负责人");

        assertThat(resolver.resolve(20L, 99L).employeeId()).isEqualTo(100L);
    }

    @Test
    void fallsBackToTheUniqueCeoWhenNoDepartmentManagerIsConfigured() {
        when(employees.hasActiveEmployeeInDepartment(20L, 99L)).thenReturn(false);
        when(organizations.departmentManagerHierarchy(20L)).thenReturn(List.of(ref(20L, null), ref(10L, null), ref(1L, null)));
        when(roleUsers.resolveUnique(org.mockito.ArgumentMatchers.eq("CEO"), org.mockito.ArgumentMatchers.eq("EMP_FLOW"),
                org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any(LocalDateTime.class)))
                .thenReturn(new RoleUserResolver.ResolvedRoleUser(9001L, 1L, "CEO"));
        when(employees.lifecycleSnapshot(1L)).thenReturn(employee(1L, "CEO", 2));

        assertThat(resolver.resolve(20L, 99L)).isEqualTo(new com.flowora.hr.modules.transfer.vo.JobTransferReportCandidateVO(1L, "CEO", "CEO", null));
    }

    private void summaries(Long id, String employeeNo, String name) {
        when(employees.batchSummaries(org.mockito.ArgumentMatchers.eq(List.of(id)), org.mockito.ArgumentMatchers.any(LocalDateTime.class)))
                .thenReturn(Map.of(id, new EmployeeSummary(id, employeeNo, name, null, null, null, null, "REGULAR")));
    }

    private OrganizationApprovalQueryService.DepartmentManagerRef ref(Long departmentId, Long employeeId) {
        return new OrganizationApprovalQueryService.DepartmentManagerRef(departmentId, employeeId);
    }

    private EmployeeLifecycleSnapshot employee(Long employeeId, String employeeNo, int status) {
        return new EmployeeLifecycleSnapshot(employeeId, employeeNo, status, 0, null, null, null, null,
                null, 0, 0, null, null, null, null);
    }
}
