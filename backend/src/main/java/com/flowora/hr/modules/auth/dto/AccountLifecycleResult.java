package com.flowora.hr.modules.auth.dto;

import java.time.LocalDateTime;

public record AccountLifecycleResult(
        Long userId,
        Long employeeId,
        String employeeNo,
        String accountStatus,
        Integer tokenVersion,
        boolean processed,
        boolean idempotentReplay,
        LocalDateTime processedAt,
        String failureReason
) {
}
