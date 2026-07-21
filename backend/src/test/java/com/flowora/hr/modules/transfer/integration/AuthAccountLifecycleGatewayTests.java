package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.auth.dto.AccountLifecycleResult;
import com.flowora.hr.modules.auth.dto.CreateAccountCommand;
import com.flowora.hr.modules.auth.dto.DisableAccountCommand;
import com.flowora.hr.modules.auth.service.AccountLifecycleService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthAccountLifecycleGatewayTests {
    private final AccountLifecycleService accounts = mock(AccountLifecycleService.class);
    private final AuthAccountLifecycleGateway gateway = new AuthAccountLifecycleGateway(accounts);

    @Test
    void mapsCreateCommandAndResult() {
        LocalDateTime effectiveTime = LocalDateTime.of(2026, 7, 16, 9, 30);
        LocalDateTime processedAt = effectiveTime.plusSeconds(2);
        when(accounts.createAccount(org.mockito.ArgumentMatchers.any())).thenReturn(new AccountLifecycleResult(
                9001L, 3001L, "202601001", "PASSWORD_EXPIRED", 4,
                true, false, processedAt, null));

        AccountLifecycleGateway.AccountResult result = gateway.create(
                new AccountLifecycleGateway.AccountCreateCommand(
                        3001L, "202601001", "13800000000", "employee@example.com",
                        effectiveTime, "onboard-3001-account"));

        ArgumentCaptor<CreateAccountCommand> command = ArgumentCaptor.forClass(CreateAccountCommand.class);
        verify(accounts).createAccount(command.capture());
        assertThat(command.getValue()).isEqualTo(new CreateAccountCommand(
                3001L, "202601001", "13800000000", "employee@example.com",
                effectiveTime, "onboard-3001-account"));
        assertThat(result).isEqualTo(new AccountLifecycleGateway.AccountResult(
                9001L, "PASSWORD_EXPIRED", 4, true, false, null));
    }

    @Test
    void mapsDisableCommandAndReplayResult() {
        LocalDateTime effectiveTime = LocalDateTime.of(2026, 7, 31, 18, 0);
        when(accounts.disableAccount(org.mockito.ArgumentMatchers.any())).thenReturn(new AccountLifecycleResult(
                9001L, 3001L, "202601001", "DISABLED", 5,
                true, true, effectiveTime, "already disabled"));

        AccountLifecycleGateway.AccountResult result = gateway.disable(
                new AccountLifecycleGateway.AccountDisableCommand(
                        3001L, "202601001", "RESIGNATION", effectiveTime,
                        "resign-3001-account"));

        ArgumentCaptor<DisableAccountCommand> command = ArgumentCaptor.forClass(DisableAccountCommand.class);
        verify(accounts).disableAccount(command.capture());
        assertThat(command.getValue()).isEqualTo(new DisableAccountCommand(
                3001L, "202601001", "RESIGNATION", effectiveTime,
                "resign-3001-account"));
        assertThat(result).isEqualTo(new AccountLifecycleGateway.AccountResult(
                9001L, "DISABLED", 5, true, true, "already disabled"));
    }
}
