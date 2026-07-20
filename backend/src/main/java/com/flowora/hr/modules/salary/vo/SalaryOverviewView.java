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
        List<TrendValue> netSalaryTrend,
        List<CostTrendValue> costTrend,
        List<ItemCompositionValue> itemComposition,
        List<SalaryChangeValue> salaryChangeDistribution) {

    public record StatusValue(String status, int count) { }

    public record TrendValue(String month, BigDecimal value) { }

    public record CostTrendValue(String month, BigDecimal grossSalary, BigDecimal netSalary) { }

    public record ItemCompositionValue(String itemName, BigDecimal amount) { }

    public record SalaryChangeValue(String range, int count) { }
}
