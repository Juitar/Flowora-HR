package com.flowora.hr.modules.auth.service;

import com.flowora.hr.modules.auth.dto.AccountLifecycleResult;
import com.flowora.hr.modules.auth.dto.CreateAccountCommand;
import com.flowora.hr.modules.auth.dto.DisableAccountCommand;

public interface AccountLifecycleService {
    AccountLifecycleResult createAccount(CreateAccountCommand command);

    AccountLifecycleResult disableAccount(DisableAccountCommand command);
}
