package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.dto.SalaryAccountCommand;
import com.flowora.hr.modules.salary.dto.SalaryItemCommand;
import com.flowora.hr.modules.salary.entity.SalaryAccount;
import com.flowora.hr.modules.salary.entity.SalaryItem;

public interface SalaryConfigurationService {
    SalaryAccount createAccount(SalaryAccountCommand command);

    SalaryAccount updateAccount(Long accountId, SalaryAccountCommand command);

    SalaryItem createItem(SalaryItemCommand command);

    SalaryItem updateItem(Long itemId, SalaryItemCommand command);
}
