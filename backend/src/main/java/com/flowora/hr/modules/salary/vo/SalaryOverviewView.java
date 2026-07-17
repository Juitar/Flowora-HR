package com.flowora.hr.modules.salary.vo;

import java.math.BigDecimal;
import java.util.List;

public record SalaryOverviewView(
        String salaryMonth,
        int batchCount,
        int employeeCount,
        BigDecimal totalGrossSalary,
        BigDecimal totalDeduction,
        BigDecimal totalTax,
        BigDecimal totalNetSalary,
        List<StatusValue> statusDistribution,
        List<TrendValue> netSalaryTrend) {

    public record StatusValue(String status, int count) { }

    public record TrendValue(String month, BigDecimal value) { }
}
