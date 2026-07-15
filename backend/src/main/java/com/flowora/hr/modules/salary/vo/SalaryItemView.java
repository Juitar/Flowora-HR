package com.flowora.hr.modules.salary.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;

public record SalaryItemView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                             @JsonSerialize(using = ToStringSerializer.class) Long accountId,
                             String itemCode, String itemName,
                             String itemType, String formulaExpression, BigDecimal defaultAmount,
                             Boolean editable, Integer sortOrder, String status) {
}
