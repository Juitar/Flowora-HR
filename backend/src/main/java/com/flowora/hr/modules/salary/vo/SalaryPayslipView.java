package com.flowora.hr.modules.salary.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SalaryPayslipView(
        @JsonSerialize(using = ToStringSerializer.class) Long payslipId,
        @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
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
