package com.flowora.hr.modules.salary.dto;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

@Value
@Builder
public class SalaryCostSource {
    Long batchId;
    Long employeeId;
    String salaryMonth;
    String batchStatus;
    BigDecimal grossSalary;
    BigDecimal deductionAmount;
    BigDecimal taxAmount;
    BigDecimal netSalary;
}
