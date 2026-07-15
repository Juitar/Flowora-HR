package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.salary.entity.SalaryAdjustment;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.entity.SalaryProfileSnapshot;
import com.flowora.hr.modules.salary.service.impl.SalaryEmployeeCalculatorImpl;
import com.flowora.hr.modules.salary.service.impl.SalaryFormulaEngineImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SalaryEmployeeCalculatorTests {
    private final SalaryEmployeeCalculator calculator = new SalaryEmployeeCalculatorImpl(
            new SalaryFormulaEngineImpl(), new SalaryTaxCalculator());

    @Test
    void calculatesFormulaManualAdjustmentTaxAndNetWithDocumentedRounding() {
        SalaryAdjustment older = adjustment(1L, "PERFORMANCE", "900", LocalDateTime.of(2026, 7, 1, 9, 0));
        SalaryAdjustment latest = adjustment(2L, "PERFORMANCE", "1000", LocalDateTime.of(2026, 7, 2, 9, 0));

        var result = calculator.calculate(88L, YearMonth.of(2026, 7), profile(), attendance(), List.of(
                item("BASE", "基本工资", "EARNING", "BASE_SALARY * PROBATION_RATIO", null, 1),
                item("ALLOWANCE", "岗位津贴", "EARNING", "POSITION_ALLOWANCE * PROBATION_RATIO", null, 2),
                item("PERFORMANCE", "绩效", "EARNING", "PERFORMANCE_BONUS", null, 3),
                item("SOCIAL", "社保", "DEDUCTION", "SOCIAL_SECURITY", null, 4),
                item("HOUSING", "公积金", "DEDUCTION", "HOUSING_FUND", null, 5),
                item("TAX", "个税", "TAX", null, null, 6),
                item("NET", "实发", "NET", null, null, 7)
        ), List.of(older, latest), null);

        assertEquals(new BigDecimal("9800.00"), result.payslip().getGrossSalary());
        assertEquals(new BigDecimal("1600.00"), result.payslip().getDeductionAmount());
        assertEquals(new BigDecimal("0.00"), result.payslip().getTaxAmount());
        assertEquals(new BigDecimal("8200.00"), result.payslip().getNetSalary());
        assertEquals("MANUAL", result.details().stream()
                .filter(detail -> "PERFORMANCE".equals(detail.getItemCode())).findFirst().orElseThrow().getSourceType());
        assertEquals(new BigDecimal("35000.00"), result.taxAccumulation().getAccumulatedDeduction());
        assertEquals(new BigDecimal("1600.00"), result.taxAccumulation().getAccumulatedSpecialDeduction());
        assertFalse(result.anomaly());
    }

    @Test
    void keepsNegativeNetAsAnomalyInsteadOfClampingIt() {
        var result = calculator.calculate(88L, YearMonth.of(2026, 7), profile(), attendance(), List.of(
                item("BASE", "基本工资", "EARNING", null, new BigDecimal("1000"), 1),
                item("LARGE_DEDUCTION", "大额扣款", "DEDUCTION", null, new BigDecimal("2000"), 2),
                item("TAX", "个税", "TAX", null, null, 3),
                item("NET", "实发", "NET", null, null, 4)
        ), List.of(), null);

        assertEquals(new BigDecimal("-1000.00"), result.payslip().getNetSalary());
        assertTrue(result.anomaly());
        assertEquals("NEGATIVE_NET_SALARY", result.anomalyMessage());
    }

    @Test
    void recordsDocumentedAttendanceWarningsWithoutBlockingCalculation() {
        ConfirmedMonthlySummary attendance = attendance(new BigDecimal("16"), new BigDecimal("51"));
        var result = calculator.calculate(88L, YearMonth.of(2026, 7), profile(), attendance, List.of(
                item("BASE", "基本工资", "EARNING", null, new BigDecimal("1000"), 1),
                item("TAX", "个税", "TAX", null, null, 2),
                item("NET", "实发", "NET", null, null, 3)
        ), List.of(), null);

        assertEquals("WARN", result.payslip().getCalculationStatus());
        assertTrue(result.payslip().getAnomalyMessage().contains("LONG_LEAVE"));
        assertTrue(result.payslip().getAnomalyMessage().contains("OVERTIME_OVER_50_HOURS"));
        assertFalse(result.anomaly());
    }

    private SalaryProfileSnapshot profile() {
        SalaryProfileSnapshot profile = new SalaryProfileSnapshot();
        profile.setEmployeeId(7L);
        profile.setAccountId(3L);
        profile.setBaseSalary(new BigDecimal("10000"));
        profile.setPositionAllowance(new BigDecimal("1000"));
        profile.setPerformanceBase(new BigDecimal("500"));
        profile.setProbationRatio(new BigDecimal("0.8"));
        profile.setSocialSecurityBase(new BigDecimal("8000"));
        profile.setSocialSecurityRate(new BigDecimal("0.1"));
        profile.setHousingFundBase(new BigDecimal("8000"));
        profile.setHousingFundRate(new BigDecimal("0.1"));
        return profile;
    }

    private ConfirmedMonthlySummary attendance() {
        return attendance(BigDecimal.ZERO, BigDecimal.ZERO);
    }

    private ConfirmedMonthlySummary attendance(BigDecimal leaveDays, BigDecimal overtimeHours) {
        return ConfirmedMonthlySummary.builder().employeeId(7L).summaryMonth("2026-07").status("CONFIRMED")
                .workDays(new BigDecimal("23")).actualWorkDays(new BigDecimal("23"))
                .lateCount(0).lateMinutes(0).earlyLeaveCount(0).earlyLeaveMinutes(0)
                .absenceDays(BigDecimal.ZERO).leaveDays(leaveDays).paidLeaveDays(BigDecimal.ZERO)
                .unpaidLeaveDays(BigDecimal.ZERO).overtimeHours(overtimeHours)
                .compTimeHours(BigDecimal.ZERO).payableOvertimeHours(BigDecimal.ZERO).build();
    }

    private SalaryItem item(String code, String name, String type, String formula, BigDecimal amount, int order) {
        SalaryItem item = new SalaryItem();
        item.setAccountId(3L);
        item.setItemCode(code);
        item.setItemName(name);
        item.setItemType(type);
        item.setFormulaExpression(formula);
        item.setDefaultAmount(amount);
        item.setSortOrder(order);
        item.setStatus("ENABLED");
        return item;
    }

    private SalaryAdjustment adjustment(Long id, String code, String amount, LocalDateTime time) {
        SalaryAdjustment adjustment = new SalaryAdjustment();
        adjustment.setId(id);
        adjustment.setEmployeeId(7L);
        adjustment.setItemCode(code);
        adjustment.setAfterAmount(new BigDecimal(amount));
        adjustment.setReason("绩效调整");
        adjustment.setCreateTime(time);
        return adjustment;
    }
}
