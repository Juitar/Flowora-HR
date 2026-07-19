package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.dto.AccountAuthorization;
import com.flowora.hr.modules.auth.service.AccountAuthorizationService;
import com.flowora.hr.modules.permission.entity.SysRole;
import com.flowora.hr.modules.permission.entity.SysUserRole;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.mapper.SysUserRoleMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PermissionAccountProvisioningServiceImplTests {
    private final SysRoleMapper roles = mock(SysRoleMapper.class);
    private final SysUserRoleMapper userRoles = mock(SysUserRoleMapper.class);
    private final AccountAuthorizationService accounts = mock(AccountAuthorizationService.class);
    private final PermissionAccountProvisioningServiceImpl service =
            new PermissionAccountProvisioningServiceImpl(roles, userRoles, accounts);

    @Test
    void assignsTheEnabledBuiltInRoleWithoutInvalidatingANewAccountSession() {
        when(accounts.findByUserId(1001L)).thenReturn(Optional.of(
                new AccountAuthorization(1001L, 2001L, "PASSWORD_EXPIRED", 1)));
        SysRole employee = new SysRole();
        employee.setId(6L);
        employee.setRoleCode("EMPLOYEE");
        when(roles.selectEnabledBuiltInByCode("EMPLOYEE")).thenReturn(employee);
        when(userRoles.insert(any(SysUserRole.class))).thenReturn(1);

        service.assignInitialRole(1001L, "EMPLOYEE");

        verify(roles).selectEnabledBuiltInByCode("EMPLOYEE");
        ArgumentCaptor<SysUserRole> relation = ArgumentCaptor.forClass(SysUserRole.class);
        verify(userRoles).insert(relation.capture());
        org.assertj.core.api.Assertions.assertThat(relation.getValue().getUserId()).isEqualTo(1001L);
        org.assertj.core.api.Assertions.assertThat(relation.getValue().getRoleId()).isEqualTo(6L);
        org.assertj.core.api.Assertions.assertThat(relation.getValue().getIsDeleted()).isFalse();
        verify(accounts, never()).invalidateUserSession(any());
    }

    @Test
    void rejectsAnUnavailableDefaultRole() {
        when(accounts.findByUserId(1001L)).thenReturn(Optional.of(
                new AccountAuthorization(1001L, 2001L, "PASSWORD_EXPIRED", 1)));

        assertThatThrownBy(() -> service.assignInitialRole(1001L, "EMPLOYEE"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("unavailable");

        verify(userRoles, never()).insert(any(SysUserRole.class));
    }
}
