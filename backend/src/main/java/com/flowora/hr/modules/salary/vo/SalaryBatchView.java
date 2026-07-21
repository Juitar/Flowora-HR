package com.flowora.hr.modules.salary.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SalaryBatchView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                              String salaryMonth, String batchName, String businessCode,
                              String employeeScope, String status, BigDecimal totalGrossSalary,
                              BigDecimal totalDeduction, BigDecimal totalTax, BigDecimal totalNetSalary,
                              Integer retryCount, String lastFailureType, String lastFailureMessage,
                              LocalDateTime calculateTime, LocalDateTime submitTime,
                              LocalDateTime approveTime, LocalDateTime publishTime,
                              LocalDateTime paidTime, Integer version) {
}
