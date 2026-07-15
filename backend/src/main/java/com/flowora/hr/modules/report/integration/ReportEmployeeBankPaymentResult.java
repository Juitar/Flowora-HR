package com.flowora.hr.modules.report.integration;

import java.util.List;

public record ReportEmployeeBankPaymentResult(
        List<ReportEmployeeBankPaymentSource> records,
        List<ReportEmployeeBankPaymentMissing> missingEmployees
) {
    public ReportEmployeeBankPaymentResult {
        records = records == null ? List.of() : List.copyOf(records);
        missingEmployees = missingEmployees == null ? List.of() : List.copyOf(missingEmployees);
    }
}
