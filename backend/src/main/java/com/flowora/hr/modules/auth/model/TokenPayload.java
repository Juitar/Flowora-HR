package com.flowora.hr.modules.auth.model;

import java.time.Instant;

public record TokenPayload(
        Long userId,
        Long employeeId,
        String employeeNo,
        Integer tokenVersion,
        String jti,
        Instant expiresAt
) {
}
