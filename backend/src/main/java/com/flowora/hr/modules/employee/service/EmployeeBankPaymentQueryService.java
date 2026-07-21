package com.flowora.hr.modules.employee.service;

import com.flowora.hr.modules.employee.dto.BankPaymentEmployeeBatchQuery;
import com.flowora.hr.modules.employee.vo.BankPaymentEmployeeBatchResult;

public interface EmployeeBankPaymentQueryService {
    BankPaymentEmployeeBatchResult query(BankPaymentEmployeeBatchQuery query);
}
