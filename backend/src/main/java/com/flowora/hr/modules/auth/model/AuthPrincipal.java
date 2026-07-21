package com.flowora.hr.modules.auth.model;

import java.util.List;
import java.util.Set;

public record AuthPrincipal(
        Long userId,
        Long employeeId,
        String employeeNo,
        String realName,
        Integer tokenVersion,
        List<String> roleCodes,
        Set<String> permissionCodes
) {
}
