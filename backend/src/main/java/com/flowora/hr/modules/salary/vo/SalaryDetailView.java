package com.flowora.hr.modules.salary.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;

public record SalaryDetailView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                               @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
                               String itemCode, String itemName,
                               BigDecimal amount, String sourceType, String remark) {
}
