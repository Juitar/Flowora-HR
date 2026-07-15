package com.flowora.hr.modules.permission.model;

import com.flowora.hr.modules.permission.vo.MenuVO;

import java.util.List;
import java.util.Set;

public record PermissionContext(
        Long userId,
        Long employeeId,
        List<String> roleCodes,
        Set<String> permissionCodes,
        String dataScope,
        int permissionVersion,
        List<MenuVO> menus
) {
    public boolean hasPermission(String permissionCode) {
        return permissionCodes.contains(permissionCode);
    }
}
