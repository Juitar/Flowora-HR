package com.flowora.hr.modules.permission.dto;

public record PermissionRecipientAccount(
        Long userId,
        String email,
        String mobile,
        String accountStatus
) {
}
