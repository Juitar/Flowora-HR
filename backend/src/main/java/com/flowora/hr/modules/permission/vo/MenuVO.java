package com.flowora.hr.modules.permission.vo;

import java.util.List;

public record MenuVO(
        String id,
        String permissionCode,
        String name,
        String path,
        String component,
        String icon,
        int sortOrder,
        List<MenuVO> children
) {
}
