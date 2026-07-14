package com.flowora.hr.modules.attendance.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CheckinCommand {
    @NotBlank
    private String checkType;
    @NotBlank
    private String deviceId;
    @NotNull @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;
    @NotNull @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;
}
