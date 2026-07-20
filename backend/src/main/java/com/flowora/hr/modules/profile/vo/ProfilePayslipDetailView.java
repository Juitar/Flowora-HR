package com.flowora.hr.modules.profile.vo;

import com.flowora.hr.modules.salary.vo.SalaryPayslipItemView;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ProfilePayslipDetailView(
        String payslipId,
        String employeeId,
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
