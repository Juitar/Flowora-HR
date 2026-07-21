package com.flowora.hr.modules.auth.dto;

public record AccountAuthorization(
        Long userId,
        Long employeeId,
        String status,
        int tokenVersion
) {
}
