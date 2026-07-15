package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.modules.auth.dto.AccountAuthorization;
import com.flowora.hr.modules.auth.service.AccountAuthorizationService;
import com.flowora.hr.modules.permission.dto.AssignUserRolesRequest;
import com.flowora.hr.modules.permission.entity.SysRole;
import com.flowora.hr.modules.permission.mapper.SysPermissionMapper;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.mapper.SysRolePermissionMapper;
import com.flowora.hr.modules.permission.mapper.SysUserRoleMapper;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyCollection;

@ExtendWith(MockitoExtension.class)
class PermissionManagementServiceImplTests {
    @Mock private SysRoleMapper roleMapper;
    @Mock private SysPermissionMapper permissionMapper;
    @Mock private SysUserRoleMapper userRoleMapper;
    @Mock private SysRolePermissionMapper rolePermissionMapper;
    @Mock private AccountAuthorizationService accountAuthorizations;
    @Mock private PermissionApplicationService permissionApplicationService;

    @Test
    void replacesUserRolesAndInvalidatesExistingTokenVersion() {
        long userId = 1001L;
        long roleId = 2001L;
        SysRole employee = new SysRole();
        employee.setId(roleId);
        employee.setRoleCode("EMPLOYEE");
        employee.setStatus(true);
        employee.setIsDeleted(false);

        when(accountAuthorizations.findByUserId(userId)).thenReturn(java.util.Optional.of(
                new AccountAuthorization(userId, 3001L, "ACTIVE", 4)));
        when(roleMapper.selectBatchIds(anyCollection())).thenReturn(List.of(employee));

        service().assignUserRoles(userId,
                new AssignUserRolesRequest(List.of(roleId), 4, "request-1"), 999L);

        verify(userRoleMapper).deleteAllByUserId(userId);
        ArgumentCaptor<com.flowora.hr.modules.permission.entity.SysUserRole> captor =
                ArgumentCaptor.forClass(com.flowora.hr.modules.permission.entity.SysUserRole.class);
        verify(userRoleMapper).insert(captor.capture());
        assertThat(captor.getValue().getRoleId()).isEqualTo(roleId);
        verify(accountAuthorizations).invalidateUserSession(userId);
        verify(permissionApplicationService).evictUser(userId);
    }

    private PermissionManagementServiceImpl service() {
        return new PermissionManagementServiceImpl(roleMapper, permissionMapper, userRoleMapper,
                rolePermissionMapper, accountAuthorizations, permissionApplicationService);
    }
}
