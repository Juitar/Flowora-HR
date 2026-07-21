package com.flowora.hr.modules.transfer.integration;

import java.time.LocalDateTime;

/** Caller-side contract owned by the authentication and account module. */
public interface AccountLifecycleGateway {
    AccountResult create(AccountCreateCommand command);

    AccountResult disable(AccountDisableCommand command);

    record AccountCreateCommand(Long employeeId, String employeeNo, String mobile, String email,
                                LocalDateTime effectiveTime, String requestId) {
    }

    record AccountDisableCommand(Long employeeId, String employeeNo, String reason,
                                 LocalDateTime effectiveTime, String requestId) {
    }

    record AccountResult(Long userId, String accountStatus, Integer tokenVersion,
                         boolean processed, boolean idempotentReplay, String failureReason) {
    }
}
