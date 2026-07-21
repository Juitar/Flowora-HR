package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.modules.auth.dto.AccountAuthorization;
import com.flowora.hr.modules.auth.service.AccountAuthorizationService;
import com.flowora.hr.modules.permission.dto.AssignRolePermissionsRequest;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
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
    void replacesRolePermissionsOnlyAfterAtomicallyAdvancingVersion() {
        long roleId = 2001L;
        long permissionId = 3001L;
        long operatorId = 999L;
        SysRole role = builtInRole(roleId, 3);

        when(roleMapper.selectById(roleId)).thenReturn(role);
        when(permissionMapper.selectCount(any())).thenReturn(1L);
        when(roleMapper.advancePermissionVersion(roleId, 3, operatorId)).thenReturn(1);
        when(roleMapper.selectUserIdsByRoleId(roleId)).thenReturn(List.of(1001L));

        service().assignRolePermissions(roleId,
                new AssignRolePermissionsRequest(List.of(permissionId), 3, "request-1"), operatorId);

        var order = org.mockito.Mockito.inOrder(roleMapper, rolePermissionMapper);
        order.verify(roleMapper).advancePermissionVersion(roleId, 3, operatorId);
        order.verify(rolePermissionMapper).deleteAllByRoleId(roleId);
        ArgumentCaptor<com.flowora.hr.modules.permission.entity.SysRolePermission> captor =
                ArgumentCaptor.forClass(com.flowora.hr.modules.permission.entity.SysRolePermission.class);
        verify(rolePermissionMapper).insert(captor.capture());
        assertThat(captor.getValue().getPermissionId()).isEqualTo(permissionId);
        verify(accountAuthorizations).invalidateUserSessions(List.of(1001L));
    }

    @Test
    void keepsExistingRolePermissionsWhenConcurrentVersionAdvanceLoses() {
        long roleId = 2001L;
        long operatorId = 999L;
        when(roleMapper.selectById(roleId)).thenReturn(builtInRole(roleId, 3));
        when(permissionMapper.selectCount(any())).thenReturn(1L);
        when(roleMapper.advancePermissionVersion(roleId, 3, operatorId)).thenReturn(0);

        assertThatThrownBy(() -> service().assignRolePermissions(roleId,
                new AssignRolePermissionsRequest(List.of(3001L), 3, "request-2"), operatorId))
                .isInstanceOfSatisfying(com.flowora.hr.common.exception.BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(
                                com.flowora.hr.modules.permission.model.PermissionErrorCode.VERSION_CONFLICT));

        verify(rolePermissionMapper, never()).deleteAllByRoleId(any());
        verify(rolePermissionMapper, never()).insert(
                any(com.flowora.hr.modules.permission.entity.SysRolePermission.class));
        verify(accountAuthorizations, never()).invalidateUserSessions(anyCollection());
    }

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

    private SysRole builtInRole(long roleId, int version) {
        SysRole role = new SysRole();
        role.setId(roleId);
        role.setRoleCode("EMPLOYEE");
        role.setStatus(true);
        role.setIsDeleted(false);
        role.setPermissionVersion(version);
        return role;
    }
}
