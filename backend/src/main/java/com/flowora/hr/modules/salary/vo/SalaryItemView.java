package com.flowora.hr.modules.salary.vo;

import java.math.BigDecimal;

public record SalaryItemView(Long id, Long accountId, String itemCode, String itemName,
                             String itemType, String formulaExpression, BigDecimal defaultAmount,
                             Boolean editable, Integer sortOrder, String status) {
}
