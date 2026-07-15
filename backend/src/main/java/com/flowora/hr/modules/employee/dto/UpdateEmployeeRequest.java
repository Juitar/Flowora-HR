package com.flowora.hr.modules.employee.dto;
import jakarta.validation.constraints.*; import java.util.Map;
public record UpdateEmployeeRequest(@NotNull @Min(0) Integer version,@NotEmpty Map<String,Object> fields) {}
