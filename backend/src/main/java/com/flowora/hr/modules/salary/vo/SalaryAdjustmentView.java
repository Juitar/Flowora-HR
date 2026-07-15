package com.flowora.hr.modules.salary.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SalaryAdjustmentView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                   @JsonSerialize(using = ToStringSerializer.class) Long batchId,
                                   @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
                                   String itemCode,
                                   BigDecimal beforeAmount, BigDecimal afterAmount,
                                   String reason,
                                   @JsonSerialize(using = ToStringSerializer.class) Long operatorId,
                                   LocalDateTime createTime) {
}
