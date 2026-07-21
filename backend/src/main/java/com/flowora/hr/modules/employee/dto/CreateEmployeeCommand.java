package com.flowora.hr.modules.employee.dto;
import com.flowora.hr.common.validation.ChineseResidentIdCard;
import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.LocalDate;
public record CreateEmployeeCommand(@NotBlank String name,@NotNull Integer gender,@NotBlank String phone,@Email @NotBlank String email,
 @NotBlank @ChineseResidentIdCard String idCard,@NotNull LocalDate hireDate,@NotNull Long departmentId,@NotNull Long positionId,String jobLevel,
 Long directReportId,String workLocation,@NotNull Integer hireType,@NotNull Integer contractType,LocalDate contractExpireDate,
 @NotNull BigDecimal probationRatio,@NotNull Long salaryAccountId,@NotNull BigDecimal baseSalary,BigDecimal positionAllowance,
 BigDecimal performanceBase,BigDecimal socialSecurityBase,BigDecimal socialSecurityRate,BigDecimal housingFundBase,
 BigDecimal housingFundRate,String bankAccount,String bankName,@NotBlank String processId,@NotBlank String processNo,@NotBlank String requestId) {}
