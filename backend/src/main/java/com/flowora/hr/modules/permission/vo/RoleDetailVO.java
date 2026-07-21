package com.flowora.hr.modules.permission.vo;

import java.util.List;

public record RoleDetailVO(
        RoleVO role,
        List<String> permissionIds
) {
}
