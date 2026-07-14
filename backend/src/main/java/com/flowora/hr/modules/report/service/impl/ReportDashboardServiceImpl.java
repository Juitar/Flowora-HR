package com.flowora.hr.modules.report.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummaryQuery;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryQueryService;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.report.dto.DecisionDashboardData;
import com.flowora.hr.modules.report.dto.DepartmentDashboardRow;
import com.flowora.hr.modules.report.dto.HrDashboardData;
import com.flowora.hr.modules.report.dto.PersonalDashboardData;
import com.flowora.hr.modules.report.dto.ReportQualityResponse;
import com.flowora.hr.modules.report.entity.ReportDataQualityIssue;
import com.flowora.hr.modules.report.entity.ReportDeptMonthlySummary;
import com.flowora.hr.modules.report.entity.ReportMetricSnapshot;
import com.flowora.hr.modules.report.mapper.ReportDataQualityIssueMapper;
import com.flowora.hr.modules.report.mapper.ReportDeptMonthlySummaryMapper;
import com.flowora.hr.modules.report.mapper.ReportMetricSnapshotMapper;
import com.flowora.hr.modules.report.service.ReportDashboardService;
import com.flowora.hr.modules.salary.dto.PayslipListView;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ReportDashboardServiceImpl implements ReportDashboardService {
    private static final Set<String> HR_METRICS = Set.of("ACTIVE_EMPLOYEE_COUNT", "PROBATION_COUNT",
            "NEW_EMPLOYEE_COUNT", "LEAVE_EMPLOYEE_COUNT", "PENDING_APPROVAL_COUNT", "ATTENDANCE_ANOMALY_COUNT");
    private final ReportMetricSnapshotMapper snapshotMapper;
    private final ReportDeptMonthlySummaryMapper departmentMapper;
    private final ReportDataQualityIssueMapper issueMapper;
    private final AttendanceMonthlySummaryQueryService attendanceService;
    private final AttendanceQueryService attendanceQueryService;
    private final SalaryQueryService salaryQueryService;

    public ReportDashboardServiceImpl(ReportMetricSnapshotMapper snapshotMapper,
                                      ReportDeptMonthlySummaryMapper departmentMapper,
                                      ReportDataQualityIssueMapper issueMapper,
                                      AttendanceMonthlySummaryQueryService attendanceService,
                                      AttendanceQueryService attendanceQueryService,
                                      SalaryQueryService salaryQueryService) {
        this.snapshotMapper = snapshotMapper;
        this.departmentMapper = departmentMapper;
        this.issueMapper = issueMapper;
        this.attendanceService = attendanceService;
        this.attendanceQueryService = attendanceQueryService;
        this.salaryQueryService = salaryQueryService;
    }

    @Override
    public ReportQualityResponse<HrDashboardData> hr(String month) {
        YearMonth value = YearMonth.parse(month);
        List<ReportMetricSnapshot> snapshots = snapshotMapper.selectList(new LambdaQueryWrapper<ReportMetricSnapshot>()
                .in(ReportMetricSnapshot::getMetricCode, HR_METRICS)
                .eq(ReportMetricSnapshot::getDimensionType, "GLOBAL")
                .le(ReportMetricSnapshot::getSnapshotDate, value.atEndOfMonth())
                .eq(ReportMetricSnapshot::getQualityStatus, "VALID")
                .orderByDesc(ReportMetricSnapshot::getSnapshotDate, ReportMetricSnapshot::getId));
        Map<String, BigDecimal> metrics = new LinkedHashMap<>();
        LocalDateTime asOf = null;
        for (ReportMetricSnapshot snapshot : snapshots) {
            metrics.putIfAbsent(snapshot.getMetricCode(), snapshot.getMetricValue());
            if (asOf == null || snapshot.getQualityCheckedTime().isAfter(asOf)) asOf = snapshot.getQualityCheckedTime();
        }
        int issues = issueCount(month, null);
        if (!metrics.keySet().containsAll(HR_METRICS)) {
            return new ReportQualityResponse<>(null, "INVALID", asOf, Math.max(1, issues), false,
                    "HR 概览尚无完整可信快照");
        }
        return new ReportQualityResponse<>(new HrDashboardData(month, Map.copyOf(metrics)), "VALID", asOf,
                issues, false, null);
    }

    @Override
    public ReportQualityResponse<List<DepartmentDashboardRow>> department(String month,
                                                                           List<Long> departmentIds) {
        YearMonth.parse(month);
        if (departmentIds == null || departmentIds.isEmpty()) {
            return new ReportQualityResponse<>(List.of(), "VALID", LocalDateTime.now(), 0, false, null);
        }
        List<ReportDeptMonthlySummary> sources = departmentMapper.selectList(
                new LambdaQueryWrapper<ReportDeptMonthlySummary>()
                        .eq(ReportDeptMonthlySummary::getSummaryMonth, month)
                        .in(ReportDeptMonthlySummary::getDepartmentId, departmentIds)
                        .orderByAsc(ReportDeptMonthlySummary::getDepartmentId));
        List<DepartmentDashboardRow> rows = sources.stream().map(this::row).toList();
        int issues = issueCount(month, departmentIds);
        boolean invalid = sources.size() != departmentIds.size()
                || sources.stream().anyMatch(item -> !"VALID".equals(item.getQualityStatus()));
        LocalDateTime asOf = sources.stream().map(ReportDeptMonthlySummary::getQualityCheckedTime)
                .max(LocalDateTime::compareTo).orElse(LocalDateTime.now());
        return new ReportQualityResponse<>(invalid ? null : rows, invalid ? "INVALID" : "VALID", asOf,
                invalid ? Math.max(1, issues) : issues, false,
                invalid ? "部门仪表盘尚无完整可信汇总" : null);
    }

    @Override
    public ReportQualityResponse<PersonalDashboardData> personal(String month, Long employeeId) {
        YearMonth value = YearMonth.parse(month);
        ConfirmedMonthlySummaryQuery query = new ConfirmedMonthlySummaryQuery();
        query.setSummaryMonth(month);
        query.setEmployeeIds(List.of(employeeId));
        List<ConfirmedMonthlySummary> attendance = attendanceService.queryConfirmed(query);
        if (attendance.size() != 1) {
            return new ReportQualityResponse<>(null, "INVALID", LocalDateTime.now(), 1, false,
                    "本人当月考勤月报尚未确认");
        }
        PayslipListView payslip = salaryQueryService.myPayslips(employeeId).stream()
                .filter(item -> month.equals(item.salaryMonth())).findFirst().orElse(null);
        PersonalDashboardData data = new PersonalDashboardData(attendance.getFirst(),
                attendanceQueryService.myBalances(employeeId, value.getYear()), payslip);
        return new ReportQualityResponse<>(data, "VALID", LocalDateTime.now(), 0, false, null);
    }

    @Override
    public ReportQualityResponse<DecisionDashboardData> decision(String month, List<Long> departmentIds) {
        ReportQualityResponse<List<DepartmentDashboardRow>> departments = department(month, departmentIds);
        if (!"VALID".equals(departments.dataQualityStatus())) {
            return new ReportQualityResponse<>(null, departments.dataQualityStatus(), departments.dataAsOf(),
                    departments.qualityIssueCount(), departments.fallbackUsed(), departments.qualityMessage());
        }
        BigDecimal total = departments.data().stream().map(DepartmentDashboardRow::salaryCost)
                .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<DecisionDashboardData.MonthlyTrendValue> salaryTrend = trend(month, departmentIds, true);
        List<DecisionDashboardData.MonthlyTrendValue> employeeTrend = trend(month, departmentIds, false);
        return new ReportQualityResponse<>(new DecisionDashboardData(month, total, departments.data(),
                salaryTrend, employeeTrend), "VALID", departments.dataAsOf(), departments.qualityIssueCount(),
                false, null);
    }

    private List<DecisionDashboardData.MonthlyTrendValue> trend(String month, List<Long> departments,
                                                                 boolean salary) {
        if (departments == null || departments.isEmpty()) return List.of();
        YearMonth end = YearMonth.parse(month);
        String start = end.minusMonths(11).toString();
        List<ReportDeptMonthlySummary> sources = departmentMapper.selectList(
                new LambdaQueryWrapper<ReportDeptMonthlySummary>()
                        .in(ReportDeptMonthlySummary::getDepartmentId, departments)
                        .between(ReportDeptMonthlySummary::getSummaryMonth, start, month)
                        .eq(ReportDeptMonthlySummary::getQualityStatus, "VALID"));
        Map<String, BigDecimal> values = new LinkedHashMap<>();
        for (ReportDeptMonthlySummary source : sources) {
            BigDecimal amount = salary ? source.getSalaryCost() : BigDecimal.valueOf(source.getEmployeeCount());
            values.merge(source.getSummaryMonth(), amount == null ? BigDecimal.ZERO : amount, BigDecimal::add);
        }
        return values.entrySet().stream().map(entry ->
                new DecisionDashboardData.MonthlyTrendValue(entry.getKey(), entry.getValue())).toList();
    }

    private DepartmentDashboardRow row(ReportDeptMonthlySummary item) {
        return new DepartmentDashboardRow(item.getDepartmentId(), item.getSummaryMonth(), item.getEmployeeCount(),
                item.getAttendanceRate(), item.getLateCount(), item.getEarlyLeaveCount(), item.getAbsenceDays(),
                item.getOvertimeHours(), item.getSalaryCost(), item.getAvgSalary(), item.getQualityStatus());
    }

    private int issueCount(String month, List<Long> departmentIds) {
        LambdaQueryWrapper<ReportDataQualityIssue> query = new LambdaQueryWrapper<ReportDataQualityIssue>()
                .eq(ReportDataQualityIssue::getSummaryMonth, month)
                .eq(ReportDataQualityIssue::getStatus, "OPEN")
                .eq(ReportDataQualityIssue::getSeverity, "ERROR");
        if (departmentIds != null && !departmentIds.isEmpty()) query.in(ReportDataQualityIssue::getDepartmentId, departmentIds);
        return Math.toIntExact(issueMapper.selectCount(query));
    }
}
