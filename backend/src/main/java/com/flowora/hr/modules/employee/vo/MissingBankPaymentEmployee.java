package com.flowora.hr.modules.employee.vo;

import com.flowora.hr.modules.employee.enums.BankPaymentMissingReason;

public record MissingBankPaymentEmployee(Long employeeId, BankPaymentMissingReason reason) {
}
