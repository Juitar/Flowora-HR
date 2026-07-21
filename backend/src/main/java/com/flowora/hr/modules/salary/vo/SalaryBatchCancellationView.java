package com.flowora.hr.modules.salary.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDateTime;

public record SalaryBatchCancellationView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                          String status, LocalDateTime canceledTime,
                                          @JsonSerialize(using = ToStringSerializer.class) Long cancelOperatorId,
                                          String cancelReason, Integer version) {
}
