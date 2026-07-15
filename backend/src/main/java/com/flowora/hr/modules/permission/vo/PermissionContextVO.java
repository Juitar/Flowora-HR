package com.flowora.hr.modules.permission.vo;

import com.flowora.hr.modules.permission.model.PermissionContext;

import java.util.List;
import java.util.Set;

public record PermissionContextVO(
        String userId,
        String employeeId,
        List<String> roleCodes,
        Set<String> permissionCodes,
        String dataScope,
        int permissionVersion,
        List<MenuVO> menus
) {
    public static PermissionContextVO from(PermissionContext context) {
        return new PermissionContextVO(id(context.userId()), id(context.employeeId()),
                context.roleCodes(), context.permissionCodes(), context.dataScope(),
                context.permissionVersion(), context.menus());
    }

    private static String id(Long value) {
        return value == null ? null : value.toString();
    }
}
