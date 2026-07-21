package com.flowora.hr.modules.auth.service;

import com.flowora.hr.modules.auth.dto.AccountLifecycleResult;
import com.flowora.hr.modules.auth.dto.CreateAccountCommand;
import com.flowora.hr.modules.auth.dto.DisableAccountCommand;

public interface AccountLifecycleService {
    AccountLifecycleResult createAccount(CreateAccountCommand command);

    /**
     * Archives an account after employment ends. The account stays disabled for audit purposes,
     * while its unique employee-number binding is released for a future employee account.
     */
    AccountLifecycleResult disableAccount(DisableAccountCommand command);
}
