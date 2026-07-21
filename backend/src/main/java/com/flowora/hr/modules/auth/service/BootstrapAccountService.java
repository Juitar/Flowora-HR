package com.flowora.hr.modules.auth.service;

import com.flowora.hr.modules.auth.dto.BootstrapAccount;

public interface BootstrapAccountService {
    BootstrapAccount ensureAccount(String employeeNo, String realName, String rawPassword);
}
