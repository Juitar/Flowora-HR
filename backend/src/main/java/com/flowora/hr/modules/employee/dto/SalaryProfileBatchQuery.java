package com.flowora.hr.modules.employee.dto;
import jakarta.validation.constraints.*; import java.time.*; import java.util.List;
public record SalaryProfileBatchQuery(@NotEmpty @Size(max=500) List<Long> employeeIds,@NotNull YearMonth salaryMonth,
 @NotNull LocalDate effectiveDate,@NotBlank String requestId) {}
