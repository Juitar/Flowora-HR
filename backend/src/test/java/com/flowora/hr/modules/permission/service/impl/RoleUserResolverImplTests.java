package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService.EmployeeScopeProjection;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.model.PermissionErrorCode;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.*;

class RoleUserResolverImplTests {
    @Test
    void resolvesOnlyAccountAndEmployeeThatAreBothActive() {
        SysRoleMapper roles = mock(SysRoleMapper.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        EmployeeScopeProjectionService employees = mock(EmployeeScopeProjectionService.class);
        LocalDateTime effectiveTime = LocalDateTime.of(2026, 7, 16, 10, 0);
        when(roles.selectUserIdsByEnabledRoleCode("CEO")).thenReturn(List.of(9L, 10L));
        when(identities.findActiveByUserId(9L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(9L, 90L, "总经理")));
        when(identities.findActiveByUserId(10L)).thenReturn(Optional.empty());
        when(employees.find(90L, effectiveTime)).thenReturn(Optional.of(summary(90L, 1L, "REGULAR")));

        var resolved = new RoleUserResolverImpl(roles, identities, employees)
                .resolveUnique("CEO", "SALARY", null, effectiveTime);

        assertThat(resolved.userId()).isEqualTo(9L);
        assertThat(resolved.employeeId()).isEqualTo(90L);
    }

    @Test
    void rejectsMultipleActiveUsersForTheSameRole() {
        SysRoleMapper roles = mock(SysRoleMapper.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        EmployeeScopeProjectionService employees = mock(EmployeeScopeProjectionService.class);
        when(roles.selectUserIdsByEnabledRoleCode("CEO")).thenReturn(List.of(9L, 10L));
        when(identities.findActiveByUserId(9L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(9L, 90L, "总经理甲")));
        when(identities.findActiveByUserId(10L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(10L, 100L, "总经理乙")));
        when(employees.find(eq(90L), any())).thenReturn(Optional.of(summary(90L, 1L, "REGULAR")));
        when(employees.find(eq(100L), any())).thenReturn(Optional.of(summary(100L, 2L, "PROBATION")));

        assertThatThrownBy(() -> new RoleUserResolverImpl(roles, identities, employees)
                .resolveUnique("CEO", "SALARY", null, LocalDateTime.now()))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> {
                            assertThat(exception.getCode()).isEqualTo(PermissionErrorCode.ROLE_USER_AMBIGUOUS);
                            assertThat(exception.getStatus().value()).isEqualTo(422);
                        });
    }

    @Test
    void returnsUnprocessableEntityWhenRoleHasNoActiveUser() {
        SysRoleMapper roles = mock(SysRoleMapper.class);
        when(roles.selectUserIdsByEnabledRoleCode("CEO")).thenReturn(List.of());

        assertThatThrownBy(() -> new RoleUserResolverImpl(roles,
                mock(UserIdentityQueryService.class), mock(EmployeeScopeProjectionService.class))
                .resolveUnique("CEO", "SALARY", null, LocalDateTime.now()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo(PermissionErrorCode.ROLE_USER_NOT_FOUND);
                    assertThat(exception.getStatus().value()).isEqualTo(422);
                });
    }

    private EmployeeScopeProjection summary(Long employeeId, Long departmentId, String status) {
        return new EmployeeScopeProjection(employeeId, departmentId, status);
    }
}
