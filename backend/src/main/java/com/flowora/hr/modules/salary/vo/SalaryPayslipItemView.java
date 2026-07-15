package com.flowora.hr.modules.salary.vo;

import java.math.BigDecimal;

public record SalaryPayslipItemView(String itemCode, String itemName, BigDecimal amount, String sourceType) {
}
