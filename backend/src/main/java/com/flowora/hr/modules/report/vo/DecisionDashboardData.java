package com.flowora.hr.modules.report.vo;

import java.math.BigDecimal;
import java.util.List;

public record DecisionDashboardData(String month, String costCaliber, BigDecimal totalLaborCost,
                                    long abnormalSalaryBatchCount,
                                    List<DepartmentDashboardRow> departmentCosts,
                                    List<MonthlyTrendValue> salaryTrend,
                                    List<MonthlyTrendValue> employeeTrend) {
    public record MonthlyTrendValue(String month, BigDecimal value) { }
}
