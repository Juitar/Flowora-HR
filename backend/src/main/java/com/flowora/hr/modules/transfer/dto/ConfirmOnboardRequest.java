package com.flowora.hr.modules.transfer.dto;import jakarta.validation.constraints.*;import java.time.LocalDate;
public record ConfirmOnboardRequest(@NotNull LocalDate actualHireDate,@NotNull Integer version,@NotBlank String requestId){}
