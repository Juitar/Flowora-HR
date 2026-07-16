package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService.EmployeeScopeProjection;
import com.flowora.hr.modules.organization.service.OrganizationScopeProjectionService;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.entity.SysRole;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DataScopeApplicationServiceImplTests {
    @Test
    void expandsDepartmentScopeAndAllowsDescendantEmployee() {
        PermissionApplicationService permissions = mock(PermissionApplicationService.class);
        EmployeeScopeProjectionService employees = mock(EmployeeScopeProjectionService.class);
        OrganizationScopeProjectionService organizations = mock(OrganizationScopeProjectionService.class);
        SysRoleMapper roles = mock(SysRoleMapper.class);
        when(permissions.getPermissionContext(1L)).thenReturn(new PermissionContext(
                1L, 100L, List.of("DEPARTMENT_MANAGER"), Set.of("emp:detail:view"),
                "DEPT_AND_CHILD", 7, List.of()));
        when(employees.find(eq(100L), any())).thenReturn(Optional.of(summary(100L, 10L)));
        when(employees.find(eq(200L), any())).thenReturn(Optional.of(summary(200L, 11L)));
        when(organizations.descendantDepartmentIds(eq(10L), any())).thenReturn(Set.of(10L, 11L));
        when(roles.selectEnabledByUserIdAndPermissionCode(1L, "emp:detail:view"))
                .thenReturn(List.of(role("DEPT_AND_CHILD")));

        var result = new DataScopeApplicationServiceImpl(permissions, employees, organizations, roles)
                .resolve(new DataScopeResolveRequest(1L, 100L, "EMPLOYEE", "emp:detail:view",
                        null, 200L, null, "request-1"));

        assertThat(result.allowed()).isTrue();
        assertThat(result.scopeType()).isEqualTo("DEPARTMENT_AND_DESCENDANTS");
        assertThat(result.departmentIds()).containsExactlyInAnyOrder(10L, 11L);
        assertThat(result.dataVersion()).isEqualTo(7);
    }

    @Test
    void selfScopeRejectsAnotherEmployee() {
        PermissionApplicationService permissions = mock(PermissionApplicationService.class);
        when(permissions.getPermissionContext(1L)).thenReturn(new PermissionContext(
                1L, 100L, List.of("EMPLOYEE"), Set.of("emp:detail:view"),
                "SELF", 2, List.of()));
        SysRoleMapper roles = mock(SysRoleMapper.class);
        when(roles.selectEnabledByUserIdAndPermissionCode(1L, "emp:detail:view"))
                .thenReturn(List.of(role("SELF")));

        var result = new DataScopeApplicationServiceImpl(permissions,
                mock(EmployeeScopeProjectionService.class), mock(OrganizationScopeProjectionService.class), roles)
                .resolve(new DataScopeResolveRequest(1L, 100L, "EMPLOYEE", "emp:detail:view",
                        null, 200L, null, "request-2"));

        assertThat(result.allowed()).isFalse();
        assertThat(result.reasonCode()).isEqualTo("OUT_OF_SCOPE");
    }

    @Test
    void usesOnlyRolesThatActuallyGrantTheRequestedPermission() {
        PermissionApplicationService permissions = mock(PermissionApplicationService.class);
        when(permissions.getPermissionContext(1L)).thenReturn(new PermissionContext(
                1L, 100L, List.of("EMPLOYEE", "FINANCE_SPECIALIST"), Set.of("emp:detail:view"),
                "SALARY_RELATED", 3, List.of()));
        SysRoleMapper roles = mock(SysRoleMapper.class);
        when(roles.selectEnabledByUserIdAndPermissionCode(1L, "emp:detail:view"))
                .thenReturn(List.of(role("SELF")));

        var result = new DataScopeApplicationServiceImpl(permissions,
                mock(EmployeeScopeProjectionService.class), mock(OrganizationScopeProjectionService.class), roles)
                .resolve(new DataScopeResolveRequest(1L, 100L, "EMPLOYEE", "emp:detail:view",
                        null, 200L, null, "request-3"));

        assertThat(result.allowed()).isFalse();
        assertThat(result.scopeType()).isEqualTo("SELF");
    }

    @Test
    void rejectsEmployeeIdentityThatDoesNotBelongToTheUser() {
        PermissionApplicationService permissions = mock(PermissionApplicationService.class);
        when(permissions.getPermissionContext(1L)).thenReturn(new PermissionContext(
                1L, 100L, List.of("EMPLOYEE"), Set.of("emp:detail:view"),
                "SELF", 1, List.of()));

        assertThatThrownBy(() -> new DataScopeApplicationServiceImpl(permissions,
                mock(EmployeeScopeProjectionService.class), mock(OrganizationScopeProjectionService.class),
                mock(SysRoleMapper.class)).resolve(new DataScopeResolveRequest(
                1L, 999L, "EMPLOYEE", "emp:detail:view", null, 999L, null, "request-spoofed")))
                .isInstanceOf(com.flowora.hr.common.exception.BusinessException.class);
    }

    @Test
    void salaryRelatedScopeDoesNotEscapeTheSalaryModule() {
        PermissionApplicationService permissions = mock(PermissionApplicationService.class);
        when(permissions.getPermissionContext(1L)).thenReturn(new PermissionContext(
                1L, 100L, List.of("FINANCE_SPECIALIST"), Set.of("process:instance:view"),
                "SALARY_RELATED", 4, List.of()));
        SysRoleMapper roles = mock(SysRoleMapper.class);
        when(roles.selectEnabledByUserIdAndPermissionCode(1L, "process:instance:view"))
                .thenReturn(List.of(role("SALARY_RELATED")));
        var service = new DataScopeApplicationServiceImpl(permissions,
                mock(EmployeeScopeProjectionService.class), mock(OrganizationScopeProjectionService.class), roles);

        var attendance = service.resolve(new DataScopeResolveRequest(1L, 100L, "ATTENDANCE",
                "process:instance:view", null, 200L, null, "request-attendance"));
        var salary = service.resolve(new DataScopeResolveRequest(1L, 100L, "SALARY",
                "process:instance:view", null, 200L, null, "request-salary"));

        assertThat(attendance.allowed()).isFalse();
        assertThat(attendance.reasonCode()).isEqualTo("OUT_OF_SCOPE");
        assertThat(salary.allowed()).isTrue();
        assertThat(salary.scopeType()).isEqualTo("SALARY_RELATED");
    }

    @Test
    void salaryRelatedScopeAllowsReportPermissionsWithoutOpeningOtherModules() {
        PermissionApplicationService permissions = mock(PermissionApplicationService.class);
        when(permissions.getPermissionContext(1L)).thenReturn(new PermissionContext(
                1L, 100L, List.of("FINANCE_SPECIALIST"), Set.of("report:salary:export"),
                "SALARY_RELATED", 4, List.of()));
        SysRoleMapper roles = mock(SysRoleMapper.class);
        when(roles.selectEnabledByUserIdAndPermissionCode(1L, "report:salary:export"))
                .thenReturn(List.of(role("SALARY_RELATED")));
        var service = new DataScopeApplicationServiceImpl(permissions,
                mock(EmployeeScopeProjectionService.class), mock(OrganizationScopeProjectionService.class), roles);

        var report = service.resolve(new DataScopeResolveRequest(1L, 100L, "REPORT",
                "report:salary:export", null, null, null, "request-report"));

        assertThat(report.allowed()).isTrue();
        assertThat(report.scopeType()).isEqualTo("SALARY_RELATED");
    }

    private EmployeeScopeProjection summary(Long employeeId, Long departmentId) {
        return new EmployeeScopeProjection(employeeId, departmentId, "REGULAR");
    }

    private SysRole role(String dataScope) {
        SysRole role = new SysRole();
        role.setDataScope(dataScope);
        return role;
    }
}
