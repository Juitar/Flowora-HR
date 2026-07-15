package com.flowora.hr.modules.report.service.impl;

import com.flowora.hr.modules.report.dto.AttendanceQualitySource;
import com.flowora.hr.modules.report.dto.DataQualityResult;
import com.flowora.hr.modules.report.dto.DataQualityViolation;
import com.flowora.hr.modules.report.dto.DepartmentSummaryCandidate;
import com.flowora.hr.modules.report.dto.ReconciliationCandidate;
import com.flowora.hr.modules.report.dto.SalaryQualitySource;
import com.flowora.hr.modules.report.service.ReportDataQualityValidator;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ReportDataQualityValidatorImpl implements ReportDataQualityValidator {
    private static final String ERROR = "ERROR";
    private static final BigDecimal MONEY_TOLERANCE = new BigDecimal("0.01");

    @Override
    public DataQualityResult validateDepartmentSummary(DepartmentSummaryCandidate candidate) {
        List<DataQualityViolation> violations = new ArrayList<>();
        if (candidate == null || candidate.departmentId() == null || isBlank(candidate.summaryMonth())) {
            violations.add(violation("REPORT", "DEPT_MONTHLY_SUMMARY", null,
                    candidate == null ? null : candidate.departmentId(), "REQUIRED_ASSOCIATION",
                    "部门月度汇总缺少必要关联"));
            return new DataQualityResult(violations);
        }

        Long departmentId = candidate.departmentId();
        checkNonNegative(violations, candidate.employeeCount(), departmentId, "employeeCount");
        checkNonNegative(violations, candidate.newEmployeeCount(), departmentId, "newEmployeeCount");
        checkNonNegative(violations, candidate.leaveEmployeeCount(), departmentId, "leaveEmployeeCount");
        checkNonNegative(violations, candidate.lateCount(), departmentId, "lateCount");
        checkNonNegative(violations, candidate.earlyLeaveCount(), departmentId, "earlyLeaveCount");
        checkNonNegative(violations, candidate.absenceDays(), departmentId, "absenceDays");
        checkNonNegative(violations, candidate.overtimeHours(), departmentId, "overtimeHours");
        checkNonNegative(violations, candidate.salaryCost(), departmentId, "salaryCost");
        checkNonNegative(violations, candidate.averageSalary(), departmentId, "averageSalary");

        if (candidate.attendanceRate() != null
                && (candidate.attendanceRate().compareTo(BigDecimal.ZERO) < 0
                || candidate.attendanceRate().compareTo(BigDecimal.ONE) > 0)) {
            violations.add(violation("REPORT", "DEPT_MONTHLY_SUMMARY", null, departmentId,
                    "ATTENDANCE_RATE_OUT_OF_RANGE", "部门汇总出勤率超出有效范围"));
        }
        return new DataQualityResult(violations);
    }

    @Override
    public DataQualityResult validateAttendanceSources(String expectedMonth, List<AttendanceQualitySource> sources) {
        List<DataQualityViolation> violations = new ArrayList<>();
        Set<Long> employees = new HashSet<>();
        for (AttendanceQualitySource source : safeList(sources)) {
            if (source == null) {
                violations.add(violation("ATTENDANCE", "ATT_MONTHLY_SUMMARY", null, null,
                        "REQUIRED_ASSOCIATION", "考勤月报缺少必要关联"));
                continue;
            }
            if (source.sourceId() == null || source.employeeId() == null || source.departmentId() == null
                    || isBlank(source.summaryMonth())) {
                violations.add(violation("ATTENDANCE", "ATT_MONTHLY_SUMMARY", source.sourceId(),
                        source.departmentId(), "REQUIRED_ASSOCIATION", "考勤月报缺少必要关联"));
                continue;
            }
            if (!employees.add(source.employeeId())) {
                violations.add(violation("ATTENDANCE", "ATT_MONTHLY_SUMMARY", source.sourceId(),
                        source.departmentId(), "DUPLICATE_SOURCE", "员工在统计范围内存在重复考勤月报"));
            }
            if (!source.summaryMonth().equals(expectedMonth)) {
                violations.add(violation("ATTENDANCE", "ATT_MONTHLY_SUMMARY", source.sourceId(),
                        source.departmentId(), "SOURCE_MONTH_MISMATCH", "考勤月报月份与统计月份不一致"));
            }
            if (!Set.of("CONFIRMED", "LOCKED").contains(source.status())) {
                violations.add(violation("ATTENDANCE", "ATT_MONTHLY_SUMMARY", source.sourceId(),
                        source.departmentId(), "SOURCE_STATUS_INVALID", "考勤月报状态不符合统计口径"));
            }
            checkAttendanceNonNegative(violations, source);
        }
        return new DataQualityResult(violations);
    }

    @Override
    public DataQualityResult validateSalarySources(String expectedMonth, String caliber,
                                                   List<SalaryQualitySource> sources) {
        Set<String> validStatuses = switch (caliber) {
            case "ESTIMATED" -> Set.of("APPROVED", "PUBLISHED");
            case "ACTUAL" -> Set.of("PAID", "LOCKED");
            default -> Set.of();
        };
        List<DataQualityViolation> violations = new ArrayList<>();
        Set<String> sourceIds = new HashSet<>();
        for (SalaryQualitySource source : safeList(sources)) {
            if (source == null) {
                violations.add(violation("SALARY", "SALARY_BATCH", null, null,
                        "REQUIRED_ASSOCIATION", "薪资来源缺少必要关联"));
                continue;
            }
            if (source.sourceId() == null || source.departmentId() == null || isBlank(source.salaryMonth())) {
                violations.add(violation("SALARY", "SALARY_BATCH", source.sourceId(), source.departmentId(),
                        "REQUIRED_ASSOCIATION", "薪资来源缺少必要关联"));
                continue;
            }
            if (!sourceIds.add(source.sourceId() + ":" + source.departmentId())) {
                violations.add(violation("SALARY", "SALARY_BATCH", source.sourceId(), source.departmentId(),
                        "DUPLICATE_SOURCE", "统计范围内存在重复薪资来源"));
            }
            if (!source.salaryMonth().equals(expectedMonth)) {
                violations.add(violation("SALARY", "SALARY_BATCH", source.sourceId(), source.departmentId(),
                        "SOURCE_MONTH_MISMATCH", "薪资来源月份与统计月份不一致"));
            }
            if (!validStatuses.contains(source.status())) {
                violations.add(violation("SALARY", "SALARY_BATCH", source.sourceId(), source.departmentId(),
                        "SOURCE_STATUS_INVALID", "薪资来源状态不符合统计口径"));
            }
            checkNonNegative(violations, source.salaryCost(), "SALARY", "SALARY_BATCH",
                    source.sourceId(), source.departmentId(), "salaryCost");
        }
        return new DataQualityResult(violations);
    }

    @Override
    public DataQualityResult validateReconciliation(ReconciliationCandidate candidate) {
        List<DataQualityViolation> violations = new ArrayList<>();
        if (candidate == null || candidate.expected() == null || candidate.actual() == null) {
            violations.add(violation("REPORT", "RECONCILIATION", null, null,
                    "REQUIRED_ASSOCIATION", "汇总对账缺少必要数值"));
            return new DataQualityResult(violations);
        }
        BigDecimal difference = candidate.expected().subtract(candidate.actual()).abs();
        boolean mismatch = candidate.money()
                ? difference.compareTo(MONEY_TOLERANCE) > 0
                : difference.compareTo(BigDecimal.ZERO) != 0;
        if (mismatch) {
            violations.add(violation(candidate.dataDomain(), candidate.sourceType(), candidate.sourceId(),
                    candidate.departmentId(), "RECONCILIATION_MISMATCH", "汇总结果与合格来源数据不一致"));
        }
        return new DataQualityResult(violations);
    }

    @Override
    public BigDecimal divideOrNull(BigDecimal numerator, BigDecimal denominator, int scale) {
        if (numerator == null || denominator == null || denominator.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return numerator.divide(denominator, scale, RoundingMode.HALF_UP);
    }

    private void checkAttendanceNonNegative(List<DataQualityViolation> violations,
                                            AttendanceQualitySource source) {
        checkNonNegative(violations, source.workDays(), "ATTENDANCE", "ATT_MONTHLY_SUMMARY",
                source.sourceId(), source.departmentId(), "workDays");
        checkNonNegative(violations, source.actualWorkDays(), "ATTENDANCE", "ATT_MONTHLY_SUMMARY",
                source.sourceId(), source.departmentId(), "actualWorkDays");
        checkNonNegative(violations, source.lateCount(), "ATTENDANCE", "ATT_MONTHLY_SUMMARY",
                source.sourceId(), source.departmentId(), "lateCount");
        checkNonNegative(violations, source.earlyLeaveCount(), "ATTENDANCE", "ATT_MONTHLY_SUMMARY",
                source.sourceId(), source.departmentId(), "earlyLeaveCount");
        checkNonNegative(violations, source.absenceDays(), "ATTENDANCE", "ATT_MONTHLY_SUMMARY",
                source.sourceId(), source.departmentId(), "absenceDays");
        checkNonNegative(violations, source.overtimeHours(), "ATTENDANCE", "ATT_MONTHLY_SUMMARY",
                source.sourceId(), source.departmentId(), "overtimeHours");
    }

    private void checkNonNegative(List<DataQualityViolation> violations, Number value,
                                  Long departmentId, String field) {
        checkNonNegative(violations, value, "REPORT", "DEPT_MONTHLY_SUMMARY", null, departmentId, field);
    }

    private void checkNonNegative(List<DataQualityViolation> violations, Number value, String domain,
                                  String sourceType, Long sourceId, Long departmentId, String field) {
        if (value != null && new BigDecimal(value.toString()).compareTo(BigDecimal.ZERO) < 0) {
            violations.add(violation(domain, sourceType, sourceId, departmentId,
                    "NEGATIVE_VALUE", "数值字段 " + field + " 小于零"));
        }
    }

    private DataQualityViolation violation(String domain, String sourceType, Long sourceId,
                                           Long departmentId, String ruleCode, String message) {
        return new DataQualityViolation(domain, sourceType, sourceId, departmentId,
                ruleCode, ERROR, message);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }
}
