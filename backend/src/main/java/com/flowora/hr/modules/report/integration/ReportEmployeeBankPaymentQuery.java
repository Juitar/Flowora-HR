package com.flowora.hr.modules.report.integration;

import java.time.LocalDate;
import java.util.List;

public record ReportEmployeeBankPaymentQuery(
        List<Long> employeeIds,
        String salaryMonth,
        LocalDate paymentDate,
        Long requesterId,
        String permissionCode,
        String requestId
) {
}
