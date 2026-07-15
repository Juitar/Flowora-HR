package com.flowora.hr.modules.salary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SalaryItemCommand(
        @NotNull @Positive Long accountId,
        @NotBlank @Size(max = 50) String itemCode,
        @NotBlank @Size(max = 100) String itemName,
        @NotBlank String itemType,
        @Size(max = 1000) String formulaExpression,
        BigDecimal defaultAmount,
        @NotNull Boolean editable,
        @NotNull @PositiveOrZero Integer sortOrder,
        @NotBlank String status
) {
}
