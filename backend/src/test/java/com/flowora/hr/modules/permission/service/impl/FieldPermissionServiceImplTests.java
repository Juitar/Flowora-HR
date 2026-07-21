package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.modules.permission.entity.SysRoleFieldPermission;
import com.flowora.hr.modules.permission.mapper.SysRoleFieldPermissionMapper;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class FieldPermissionServiceImplTests {
    @Test
    void mergesExplicitRoleActionsAndHidesUnknownFields() {
        SysRoleFieldPermissionMapper mapper = mock(SysRoleFieldPermissionMapper.class);
        PermissionApplicationService permissions = mock(PermissionApplicationService.class);
        when(mapper.selectEnabledByUserAndResource(1L, "employee.detail")).thenReturn(List.of(
                field("phone", "READABLE", null), field("phone", "EDITABLE", null),
                field("bankAccount", "MASKED", "KEEP_LAST_4")));
        when(permissions.getPermissionContext(1L)).thenReturn(new PermissionContext(
                1L, 100L, List.of("HR_SPECIALIST"), Set.of(), "ALL_EMPLOYEE", 5, List.of()));

        var result = new FieldPermissionServiceImpl(mapper, permissions)
                .decideFields(1L, "employee.detail", Set.of("phone", "bankAccount", "idCard"));

        assertThat(result.decisions().get("phone").action()).isEqualTo("EDITABLE");
        assertThat(result.decisions().get("bankAccount").action()).isEqualTo("MASKED");
        assertThat(result.decisions().get("idCard").action()).isEqualTo("HIDDEN");
        assertThat(result.permissionVersion()).isEqualTo(5);
    }

    private SysRoleFieldPermission field(String code, String action, String mask) {
        SysRoleFieldPermission permission = new SysRoleFieldPermission();
        permission.setFieldCode(code);
        permission.setPermissionAction(action);
        permission.setMaskType(mask);
        return permission;
    }
}
