package com.flowora.hr.modules.permission.vo;

public record RoleVO(
        String id,
        String roleCode,
        String roleName,
        String dataScope,
        String description,
        int permissionVersion
) {
}
