package com.flowora.hr.modules.auth.vo;

import java.time.LocalDateTime;

public record AccountVO(
        String userId,
        String employeeId,
        String employeeNo,
        String realName,
        String email,
        String mobile,
        String status,
        boolean firstLogin,
        int failedLoginCount,
        LocalDateTime lockedUntil,
        LocalDateTime lastLoginTime,
        String lastLoginIp,
        int tokenVersion
) {
}
