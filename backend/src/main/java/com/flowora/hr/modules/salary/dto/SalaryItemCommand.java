package com.flowora.hr.modules.salary.dto;

import java.math.BigDecimal;

public record SalaryItemCommand(
        Long accountId,
        String itemCode,
        String itemName,
        String itemType,
        String formulaExpression,
        BigDecimal defaultAmount,
        Boolean editable,
        Integer sortOrder,
        String status
) {
}
