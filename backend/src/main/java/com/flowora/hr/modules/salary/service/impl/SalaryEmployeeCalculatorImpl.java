package com.flowora.hr.modules.salary.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.salary.dto.SalaryEmployeeCalculationResult;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryAdjustment;
import com.flowora.hr.modules.salary.entity.SalaryDetail;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.entity.SalaryProfileSnapshot;
import com.flowora.hr.modules.salary.entity.TaxAccumulation;
import com.flowora.hr.modules.salary.service.SalaryEmployeeCalculator;
import com.flowora.hr.modules.salary.service.SalaryFormulaEngine;
import com.flowora.hr.modules.salary.service.SalaryTaxCalculator;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class SalaryEmployeeCalculatorImpl implements SalaryEmployeeCalculator {
    private static final BigDecimal MONTHLY_STANDARD_DEDUCTION = new BigDecimal("5000.00");
    private static final Set<String> ATTENDANCE_PARAMETERS = Set.of(
            "WORK_DAYS", "ACTUAL_WORK_DAYS", "LATE_COUNT", "LATE_MINUTES",
            "EARLY_LEAVE_COUNT", "EARLY_LEAVE_MINUTES", "ABSENCE_DAYS", "LEAVE_DAYS",
            "PAID_LEAVE_DAYS", "UNPAID_LEAVE_DAYS", "OVERTIME_HOURS", "COMP_TIME_HOURS",
            "PAYABLE_OVERTIME_HOURS");

    private final SalaryFormulaEngine formulaEngine;
    private final SalaryTaxCalculator taxCalculator;

    public SalaryEmployeeCalculatorImpl(SalaryFormulaEngine formulaEngine, SalaryTaxCalculator taxCalculator) {
        this.formulaEngine = formulaEngine;
        this.taxCalculator = taxCalculator;
    }

    @Override
    public SalaryEmployeeCalculationResult calculate(Long batchId, YearMonth salaryMonth,
                                                       SalaryProfileSnapshot profile,
                                                       ConfirmedMonthlySummary attendance,
                                                       List<SalaryItem> salaryItems,
                                                       List<SalaryAdjustment> adjustments,
                                                       TaxAccumulation priorAccumulation) {
        validateInputs(batchId, salaryMonth, profile, attendance);
        List<SalaryItem> items = validatedItems(profile, salaryItems);
        Map<String, SalaryAdjustment> latestAdjustments = latestAdjustments(profile.getEmployeeId(), adjustments);
        Map<String, BigDecimal> parameters = parameters(profile, attendance);
        List<SalaryDetail> details = new ArrayList<>();
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal deduction = BigDecimal.ZERO;
        SalaryItem taxItem = null;
        SalaryItem netItem = null;

        for (SalaryItem item : items) {
            if ("TAX".equals(item.getItemType())) {
                taxItem = item;
                continue;
            }
            if ("NET".equals(item.getItemType())) {
                netItem = item;
                continue;
            }
            SalaryAdjustment adjustment = latestAdjustments.get(item.getItemCode());
            BigDecimal amount = adjustment == null ? configuredAmount(item, parameters) : money(adjustment.getAfterAmount());
            SalaryDetail detail = detail(batchId, profile.getEmployeeId(), item, amount,
                    adjustment == null ? configuredSource(item) : "MANUAL",
                    adjustment == null ? null : adjustment.getReason());
            details.add(detail);
            if ("EARNING".equals(item.getItemType())) gross = gross.add(amount);
            else deduction = deduction.add(amount);
        }

        TaxAccumulation prior = normalizedPrior(profile.getEmployeeId(), salaryMonth.getYear(), priorAccumulation);
        BigDecimal socialSecurity = parameters.get("SOCIAL_SECURITY");
        BigDecimal housingFund = parameters.get("HOUSING_FUND");
        BigDecimal accumulatedIncome = prior.getAccumulatedIncome().add(gross);
        BigDecimal accumulatedDeduction = MONTHLY_STANDARD_DEDUCTION
                .multiply(BigDecimal.valueOf(salaryMonth.getMonthValue()));
        BigDecimal accumulatedSpecial = prior.getAccumulatedSpecialDeduction()
                .add(socialSecurity).add(housingFund);
        SalaryTaxCalculator.TaxResult tax = taxCalculator.calculate(accumulatedIncome,
                accumulatedDeduction, accumulatedSpecial, prior.getAccumulatedPaidTax());
        BigDecimal taxAmount = tax.getCurrentTax();
        BigDecimal net = money(gross.subtract(deduction).subtract(taxAmount));
        StringJoiner warnings = new StringJoiner(",");
        if (attendance.getLeaveDays().compareTo(new BigDecimal("15.00")) > 0) warnings.add("LONG_LEAVE");
        if (attendance.getOvertimeHours().compareTo(new BigDecimal("50.00")) > 0) warnings.add("OVERTIME_OVER_50_HOURS");
        if (tax.isNegativeTaxClamped()) warnings.add("NEGATIVE_TAX_CLAMPED_TO_ZERO");
        if (net.signum() < 0) warnings.add("NEGATIVE_NET_SALARY");
        String warningMessage = warnings.length() == 0 ? null : warnings.toString();
        details.add(detail(batchId, profile.getEmployeeId(), taxItem, taxAmount, "TAX", null));
        details.add(detail(batchId, profile.getEmployeeId(), netItem, net, "FORMULA",
                net.signum() < 0 ? "实发工资为负，请核查薪资配置与调整项" : null));
        details.sort(Comparator.comparing(SalaryDetail::getItemCode));

        Payslip payslip = new Payslip();
        payslip.setBatchId(batchId);
        payslip.setEmployeeId(profile.getEmployeeId());
        payslip.setSalaryMonth(salaryMonth.toString());
        payslip.setGrossSalary(money(gross));
        payslip.setDeductionAmount(money(deduction));
        payslip.setTaxAmount(taxAmount);
        payslip.setNetSalary(net);
        payslip.setCalculationStatus(net.signum() < 0 ? "ANOMALY"
                : warningMessage == null ? "NORMAL" : "WARN");
        payslip.setAnomalyMessage(warningMessage);
        payslip.setPublishStatus("DRAFT");

        TaxAccumulation updated = new TaxAccumulation();
        updated.setId(prior.getId());
        updated.setEmployeeId(profile.getEmployeeId());
        updated.setTaxYear(salaryMonth.getYear());
        updated.setAccumulatedIncome(money(accumulatedIncome));
        updated.setAccumulatedDeduction(money(accumulatedDeduction));
        updated.setAccumulatedSpecialDeduction(money(accumulatedSpecial));
        updated.setAccumulatedTaxableIncome(tax.getTaxableIncome());
        updated.setAccumulatedTax(tax.getAccumulatedTax());
        updated.setAccumulatedPaidTax(money(prior.getAccumulatedPaidTax().add(taxAmount)));
        updated.setVersion(prior.getVersion());
        return new SalaryEmployeeCalculationResult(List.copyOf(details), payslip, updated,
                net.signum() < 0, net.signum() < 0 ? "NEGATIVE_NET_SALARY" : null);
    }

    private void validateInputs(Long batchId, YearMonth month, SalaryProfileSnapshot profile,
                                ConfirmedMonthlySummary attendance) {
        if (batchId == null || month == null || profile == null || profile.getEmployeeId() == null
                || profile.getAccountId() == null || attendance == null
                || !Objects.equals(profile.getEmployeeId(), attendance.getEmployeeId())
                || !month.toString().equals(attendance.getSummaryMonth())
                || !Set.of("CONFIRMED", "LOCKED").contains(attendance.getStatus())) {
            throw business("算薪输入不完整或考勤月报未确认");
        }
    }

    private List<SalaryItem> validatedItems(SalaryProfileSnapshot profile, List<SalaryItem> source) {
        List<SalaryItem> items = (source == null ? List.<SalaryItem>of() : source).stream()
                .filter(item -> item != null && "ENABLED".equals(item.getStatus()))
                .sorted(Comparator.comparing(SalaryItem::getSortOrder, Comparator.nullsLast(Integer::compareTo)))
                .toList();
        if (items.isEmpty() || items.stream().anyMatch(item -> !Objects.equals(profile.getAccountId(), item.getAccountId()))) {
            throw business("员工账套缺少有效薪资项或薪资项归属不一致");
        }
        if (items.stream().map(SalaryItem::getItemCode).anyMatch(code -> code == null || code.isBlank())
                || new HashSet<>(items.stream().map(SalaryItem::getItemCode).toList()).size() != items.size()) {
            throw business("员工账套存在重复或无编码薪资项");
        }
        if (items.stream().filter(item -> "TAX".equals(item.getItemType())).count() != 1
                || items.stream().filter(item -> "NET".equals(item.getItemType())).count() != 1
                || items.stream().anyMatch(item -> !Set.of("EARNING", "DEDUCTION", "TAX", "NET")
                .contains(item.getItemType()))) {
            throw business("每个启用账套必须且只能包含一个个税项和一个实发项");
        }
        return items;
    }

    private Map<String, SalaryAdjustment> latestAdjustments(Long employeeId, List<SalaryAdjustment> source) {
        Map<String, SalaryAdjustment> result = new HashMap<>();
        for (SalaryAdjustment adjustment : source == null ? List.<SalaryAdjustment>of() : source) {
            if (adjustment == null || !Objects.equals(employeeId, adjustment.getEmployeeId())
                    || adjustment.getItemCode() == null) continue;
            SalaryAdjustment previous = result.get(adjustment.getItemCode());
            if (previous == null || compareAdjustment(adjustment, previous) > 0) {
                result.put(adjustment.getItemCode(), adjustment);
            }
        }
        return result;
    }

    private int compareAdjustment(SalaryAdjustment left, SalaryAdjustment right) {
        if (left.getCreateTime() != null && right.getCreateTime() != null) {
            int time = left.getCreateTime().compareTo(right.getCreateTime());
            if (time != 0) return time;
        }
        return Comparator.nullsFirst(Long::compareTo).compare(left.getId(), right.getId());
    }

    private Map<String, BigDecimal> parameters(SalaryProfileSnapshot profile, ConfirmedMonthlySummary attendance) {
        Map<String, BigDecimal> values = new LinkedHashMap<>();
        values.put("BASE_SALARY", required(profile.getBaseSalary(), "基本工资"));
        values.put("POSITION_ALLOWANCE", required(profile.getPositionAllowance(), "岗位津贴"));
        values.put("PROBATION_RATIO", required(profile.getProbationRatio(), "试用期比例"));
        values.put("PERFORMANCE_BONUS", required(profile.getPerformanceBase(), "绩效奖金"));
        values.put("WORK_DAYS", required(attendance.getWorkDays(), "应出勤天数"));
        values.put("ACTUAL_WORK_DAYS", required(attendance.getActualWorkDays(), "实际出勤天数"));
        values.put("LATE_COUNT", decimal(attendance.getLateCount(), "迟到次数"));
        values.put("LATE_MINUTES", decimal(attendance.getLateMinutes(), "迟到分钟"));
        values.put("EARLY_LEAVE_COUNT", decimal(attendance.getEarlyLeaveCount(), "早退次数"));
        values.put("EARLY_LEAVE_MINUTES", decimal(attendance.getEarlyLeaveMinutes(), "早退分钟"));
        values.put("ABSENCE_DAYS", required(attendance.getAbsenceDays(), "旷工天数"));
        values.put("LEAVE_DAYS", required(attendance.getLeaveDays(), "请假天数"));
        values.put("PAID_LEAVE_DAYS", required(attendance.getPaidLeaveDays(), "带薪假天数"));
        values.put("UNPAID_LEAVE_DAYS", required(attendance.getUnpaidLeaveDays(), "无薪假天数"));
        values.put("OVERTIME_HOURS", required(attendance.getOvertimeHours(), "加班小时"));
        values.put("COMP_TIME_HOURS", required(attendance.getCompTimeHours(), "调休小时"));
        values.put("PAYABLE_OVERTIME_HOURS", required(attendance.getPayableOvertimeHours(), "计薪加班小时"));
        values.put("SOCIAL_SECURITY", money(required(profile.getSocialSecurityBase(), "社保基数")
                .multiply(required(profile.getSocialSecurityRate(), "社保比例"))));
        values.put("HOUSING_FUND", money(required(profile.getHousingFundBase(), "公积金基数")
                .multiply(required(profile.getHousingFundRate(), "公积金比例"))));
        values.put("SPECIAL_ADDITIONAL_DEDUCTION", BigDecimal.ZERO.setScale(2));
        return Map.copyOf(values);
    }

    private BigDecimal configuredAmount(SalaryItem item, Map<String, BigDecimal> parameters) {
        boolean hasFormula = item.getFormulaExpression() != null && !item.getFormulaExpression().isBlank();
        boolean hasDefault = item.getDefaultAmount() != null;
        if (hasFormula == hasDefault) throw business("应发或扣减项配置来源不唯一");
        return hasFormula ? formulaEngine.evaluate(item.getFormulaExpression(), parameters)
                : money(item.getDefaultAmount());
    }

    private String configuredSource(SalaryItem item) {
        if (item.getFormulaExpression() == null) return "FIXED";
        return ATTENDANCE_PARAMETERS.stream().anyMatch(item.getFormulaExpression()::contains)
                ? "ATTENDANCE" : "FORMULA";
    }

    private SalaryDetail detail(Long batchId, Long employeeId, SalaryItem item, BigDecimal amount,
                                String sourceType, String remark) {
        SalaryDetail detail = new SalaryDetail();
        detail.setBatchId(batchId);
        detail.setEmployeeId(employeeId);
        detail.setItemCode(item.getItemCode());
        detail.setItemName(item.getItemName());
        detail.setAmount(money(amount));
        detail.setSourceType(sourceType);
        detail.setFormulaSnapshot(item.getFormulaExpression());
        detail.setRemark(remark);
        return detail;
    }

    private TaxAccumulation normalizedPrior(Long employeeId, int taxYear, TaxAccumulation source) {
        TaxAccumulation result = source == null ? new TaxAccumulation() : source;
        if (source != null && (!Objects.equals(employeeId, source.getEmployeeId())
                || !Objects.equals(taxYear, source.getTaxYear()))) {
            throw business("个税累计记录与员工或年度不匹配");
        }
        result.setEmployeeId(employeeId);
        result.setTaxYear(taxYear);
        result.setAccumulatedIncome(orZero(result.getAccumulatedIncome()));
        result.setAccumulatedDeduction(orZero(result.getAccumulatedDeduction()));
        result.setAccumulatedSpecialDeduction(orZero(result.getAccumulatedSpecialDeduction()));
        result.setAccumulatedTaxableIncome(orZero(result.getAccumulatedTaxableIncome()));
        result.setAccumulatedTax(orZero(result.getAccumulatedTax()));
        result.setAccumulatedPaidTax(orZero(result.getAccumulatedPaidTax()));
        if (result.getVersion() == null) result.setVersion(0);
        return result;
    }

    private BigDecimal required(BigDecimal value, String name) {
        if (value == null) throw new BusinessException(2_08_003, "算薪参数缺失: " + name);
        return value;
    }

    private BigDecimal decimal(Integer value, String name) {
        if (value == null) throw new BusinessException(2_08_003, "算薪参数缺失: " + name);
        return BigDecimal.valueOf(value);
    }

    private BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(2) : value;
    }

    private BigDecimal money(BigDecimal value) {
        if (value == null) throw business("薪资金额不能为空");
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private BusinessException business(String message) {
        return new BusinessException(2_08_001, message);
    }
}
