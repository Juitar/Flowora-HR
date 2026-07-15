package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.permission.entity.SysPermission;
import com.flowora.hr.modules.permission.entity.SysRole;
import com.flowora.hr.modules.permission.mapper.SysPermissionMapper;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.model.PermissionContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermissionApplicationServiceImplTests {
    @Mock private SysUserMapper userMapper;
    @Mock private SysRoleMapper roleMapper;
    @Mock private SysPermissionMapper permissionMapper;

    @Test
    void buildsRolesPermissionsAndNestedMenusFromDatabaseAssignments() {
        long userId = 1001L;
        SysUser user = new SysUser();
        user.setId(userId);
        user.setEmployeeId(2001L);
        user.setIsDeleted(false);

        SysRole role = new SysRole();
        role.setId(1L);
        role.setRoleCode("HR_SPECIALIST");
        role.setDataScope("ALL_EMPLOYEE");
        role.setPermissionVersion(3);

        SysPermission root = permission(10L, null, "menu:approval", "审批中心", "/approvals", 10);
        SysPermission child = permission(11L, 10L, "menu:approval:todo", "待办审批", "/approvals/todo", 20);
        SysPermission api = permission(12L, null, "process:task:approve", "审批通过", null, 30);
        api.setPermissionType("BUTTON");

        when(userMapper.selectById(userId)).thenReturn(user);
        when(roleMapper.selectEnabledByUserId(userId)).thenReturn(List.of(role));
        when(permissionMapper.selectEnabledByUserId(userId)).thenReturn(List.of(root, child, api));

        PermissionContext context = new PermissionApplicationServiceImpl(userMapper, roleMapper, permissionMapper)
                .getPermissionContext(userId);

        assertThat(context.roleCodes()).containsExactly("HR_SPECIALIST");
        assertThat(context.permissionCodes()).contains("process:task:approve");
        assertThat(context.dataScope()).isEqualTo("ALL_EMPLOYEE");
        assertThat(context.permissionVersion()).isEqualTo(3);
        assertThat(context.menus()).hasSize(1);
        assertThat(context.menus().getFirst().children()).hasSize(1);
    }

    private SysPermission permission(long id, Long parentId, String code, String name, String path, int order) {
        SysPermission permission = new SysPermission();
        permission.setId(id);
        permission.setParentId(parentId);
        permission.setPermissionCode(code);
        permission.setPermissionName(name);
        permission.setPermissionType("MENU");
        permission.setModuleCode("PROCESS");
        permission.setRoutePath(path);
        permission.setSortOrder(order);
        permission.setHidden(false);
        return permission;
    }
}
