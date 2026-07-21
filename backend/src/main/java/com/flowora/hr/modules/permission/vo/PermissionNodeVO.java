package com.flowora.hr.modules.permission.vo;

import java.util.List;

public record PermissionNodeVO(
        String id,
        String parentId,
        String permissionCode,
        String permissionName,
        String permissionType,
        String moduleCode,
        String path,
        String httpMethod,
        int sortOrder,
        List<PermissionNodeVO> children
) {
}
