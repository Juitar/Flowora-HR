package com.flowora.hr.modules.salary.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SalaryPayslipView(
        Long payslipId,
        Long employeeId,
        String salaryMonth,
        BigDecimal grossSalary,
        BigDecimal deductionAmount,
        BigDecimal taxAmount,
        BigDecimal netSalary,
        String publishStatus,
        LocalDateTime firstReadTime,
        List<SalaryPayslipItemView> items
) {
}
