package com.flowora.hr.modules.salary.dto;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

@Value
@Builder
public class SalaryDetailSource {
    Long batchId;
    Long employeeId;
    String salaryMonth;
    String batchStatus;
    String itemCode;
    String itemName;
    BigDecimal amount;
    String sourceType;
}
