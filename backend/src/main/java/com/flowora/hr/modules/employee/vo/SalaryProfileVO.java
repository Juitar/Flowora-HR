package com.flowora.hr.modules.employee.vo;
import java.math.BigDecimal; import java.time.LocalDate;
public record SalaryProfileVO(Long employeeId,boolean found,String reason,Long salaryAccountId,BigDecimal baseSalary,
 BigDecimal positionAllowance,BigDecimal performanceBase,BigDecimal probationRatio,BigDecimal socialSecurityBase,
 BigDecimal socialSecurityRate,BigDecimal housingFundBase,BigDecimal housingFundRate,LocalDate effectiveStartDate,LocalDate effectiveEndDate) {}
