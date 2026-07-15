package com.flowora.hr.modules.employee.vo;

import java.util.List;

public record BankPaymentEmployeeBatchResult(
        List<BankPaymentEmployeeInfo> records,
        List<MissingBankPaymentEmployee> missingEmployees) {
}
