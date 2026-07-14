package com.flowora.hr.modules.salary.vo;

import java.math.BigDecimal;

public record SalaryDetailView(Long id, Long employeeId, String itemCode, String itemName,
                               BigDecimal amount, String sourceType, String remark) {
}
