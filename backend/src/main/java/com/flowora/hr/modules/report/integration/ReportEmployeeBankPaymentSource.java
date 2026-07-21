package com.flowora.hr.modules.report.integration;

public record ReportEmployeeBankPaymentSource(
        Long employeeId,
        String employeeNo,
        String name,
        String bankAccount,
        String bankName
) {
}
