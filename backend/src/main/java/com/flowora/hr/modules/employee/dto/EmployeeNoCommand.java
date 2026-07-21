package com.flowora.hr.modules.employee.dto;
import com.flowora.hr.modules.employee.enums.EmployeeNoAction; import jakarta.validation.constraints.*;
public record EmployeeNoCommand(Long departmentId,String departmentCode,@NotNull @Min(2000) Integer entryYear,
 @NotBlank String requestId,@NotNull EmployeeNoAction action,String reservationId,Long employeeId) {}
