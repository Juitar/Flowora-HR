package com.flowora.hr.modules.salary.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SalaryAdjustmentView(Long id, Long batchId, Long employeeId, String itemCode,
                                   BigDecimal beforeAmount, BigDecimal afterAmount,
                                   String reason, Long operatorId, LocalDateTime createTime) {
}
