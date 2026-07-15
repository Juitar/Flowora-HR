package com.flowora.hr.modules.employee.dto;
import jakarta.validation.constraints.*;
public record UpdatePhoneRequest(@NotBlank @Pattern(regexp="^1\\d{10}$") String phone,@NotNull @Min(0) Integer version,@NotBlank String requestId) {}
