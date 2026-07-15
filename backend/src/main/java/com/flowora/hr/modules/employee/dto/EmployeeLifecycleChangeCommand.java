package com.flowora.hr.modules.employee.dto;
import com.flowora.hr.modules.employee.enums.LifecycleChangeType; import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.LocalDateTime;
public record EmployeeLifecycleChangeCommand(@NotNull Long employeeId,@NotNull LifecycleChangeType changeType,Long departmentId,
 Long positionId,String jobLevel,Long directReportId,@NotNull LocalDateTime effectiveTime,@NotBlank String processId,
 Integer expectedVersion,BigDecimal salaryAdjustment,BigDecimal newBaseSalary,@NotBlank String requestId) {}
