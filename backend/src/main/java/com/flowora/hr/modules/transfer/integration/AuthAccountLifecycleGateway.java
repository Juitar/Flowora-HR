package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.auth.dto.AccountLifecycleResult;
import com.flowora.hr.modules.auth.service.AccountLifecycleService;
import org.springframework.stereotype.Component;

@Component
public class AuthAccountLifecycleGateway implements AccountLifecycleGateway {
    private final AccountLifecycleService accounts;

    public AuthAccountLifecycleGateway(AccountLifecycleService accounts) {
        this.accounts = accounts;
    }

    @Override
    public AccountResult create(AccountCreateCommand command) {
        AccountLifecycleResult result = accounts.createAccount(
                new com.flowora.hr.modules.auth.dto.CreateAccountCommand(
                        command.employeeId(), command.employeeNo(), command.mobile(), command.email(),
                        command.effectiveTime(), command.requestId()));
        return result(result);
    }

    @Override
    public AccountResult disable(AccountDisableCommand command) {
        AccountLifecycleResult result = accounts.disableAccount(
                new com.flowora.hr.modules.auth.dto.DisableAccountCommand(
                        command.employeeId(), command.employeeNo(), command.reason(), command.effectiveTime(),
                        command.requestId()));
        return result(result);
    }

    private AccountResult result(AccountLifecycleResult result) {
        return new AccountResult(result.userId(), result.accountStatus(), result.tokenVersion(),
                result.processed(), result.idempotentReplay(), result.failureReason());
    }
}
