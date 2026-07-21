package com.flowora.hr.modules.report.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummaryQuery;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryQueryService;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.report.vo.DecisionDashboardData;
import com.flowora.hr.modules.report.vo.DepartmentDashboardRow;
import com.flowora.hr.modules.report.vo.HrDashboardData;
import com.flowora.hr.modules.report.vo.PersonalDashboardData;
import com.flowora.hr.modules.report.vo.ReportQualityResponse;
import com.flowora.hr.modules.report.entity.ReportDataQualityIssue;
import com.flowora.hr.modules.report.entity.ReportDeptMonthlySummary;
import com.flowora.hr.modules.report.integration.ReportDepartureStatisticsGateway;
import com.flowora.hr.modules.report.integration.ReportDepartureStatisticsQuery;
import com.flowora.hr.modules.report.integration.ReportDepartureStatisticsResult;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionGateway;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionQuery;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionSource;
import com.flowora.hr.modules.report.integration.ReportPendingApprovalGateway;
import com.flowora.hr.modules.report.mapper.ReportDataQualityIssueMapper;
import com.flowora.hr.modules.report.mapper.ReportDeptMonthlySummaryMapper;
import com.flowora.hr.modules.report.service.ReportDashboardService;
import com.flowora.hr.modules.report.service.ReportHistoricalEmployeePolicy;
import com.flowora.hr.modules.salary.vo.PayslipListView;
import com.flowora.hr.modules.salary.dto.SalaryCostSource;
import com.flowora.hr.modules.salary.dto.SalaryReportQuery;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import com.flowora.hr.modules.salary.service.SalaryReportQueryService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class ReportDashboardServiceImpl implements ReportDashboardService {
    private static final Logger LOG = LoggerFactory.getLogger(ReportDashboardServiceImpl.class);
    private static final Set<String> ACTIVE_STATUSES = Set.of("PROBATION", "REGULAR", "PENDING_LEAVE");
    private static final Set<String> EMPLOYEE_FIELDS = Set.of("departmentId", "employmentStatus", "entryDate");
    private static final int QUERY_CHUNK_SIZE = 500;
    private final ReportDeptMonthlySummaryMapper departmentMapper;
    private final ReportDataQualityIssueMapper issueMapper;
    private final AttendanceMonthlySummaryQueryService attendanceService;
    private final AttendanceQueryService attendanceQueryService;
    private final SalaryQueryService salaryQueryService;
    private final SalaryReportQueryService salaryReportQueryService;
    private final ObjectProvider<ReportEmployeeDimensionGateway> employeeGatewayProvider;
    private final ObjectProvider<ReportDepartureStatisticsGateway> departureGatewayProvider;
    private final ObjectProvider<ReportPendingApprovalGateway> pendingApprovalGatewayProvider;

    public ReportDashboardServiceImpl(ReportDeptMonthlySummaryMapper departmentMapper,
                                      ReportDataQualityIssueMapper issueMapper,
                                      AttendanceMonthlySummaryQueryService attendanceService,
                                      AttendanceQueryService attendanceQueryService,
                                      SalaryQueryService salaryQueryService,
                                      SalaryReportQueryService salaryReportQueryService,
                                      ObjectProvider<ReportEmployeeDimensionGateway> employeeGatewayProvider,
                                      ObjectProvider<ReportDepartureStatisticsGateway> departureGatewayProvider,
                                      ObjectProvider<ReportPendingApprovalGateway> pendingApprovalGatewayProvider) {
        this.departmentMapper = departmentMapper;
        this.issueMapper = issueMapper;
        this.attendanceService = attendanceService;
        this.attendanceQueryService = attendanceQueryService;
        this.salaryQueryService = salaryQueryService;
        this.salaryReportQueryService = salaryReportQueryService;
        this.employeeGatewayProvider = employeeGatewayProvider;
        this.departureGatewayProvider = departureGatewayProvider;
        this.pendingApprovalGatewayProvider = pendingApprovalGatewayProvider;
    }

    @Override
    public ReportQualityResponse<HrDashboardData> hr(String month, List<Long> employeeIds,
                                                      List<Long> departmentIds, Long requesterId) {
        YearMonth value = parseMonth(month);
        List<Long> employees;
        List<Long> departments;
        try {
            employees = normalizedScope(employeeIds);
            departments = normalizedScope(departmentIds);
        } catch (IllegalArgumentException exception) {
            return invalidHr(month, List.of(), "HR 概览数据范围不合法");
        }
        if (requesterId == null || requesterId <= 0) {
            return invalidHr(month, departments, "HR 概览缺少查询人上下文");
        }
        ReportEmployeeDimensionGateway employeeGateway = employeeGatewayProvider.getIfAvailable();
        ReportDepartureStatisticsGateway departureGateway = departureGatewayProvider.getIfAvailable();
        ReportPendingApprovalGateway approvalGateway = pendingApprovalGatewayProvider.getIfAvailable();
        if (employeeGateway == null || departureGateway == null || approvalGateway == null) {
            return invalidHr(month, departments, "HR 概览实时聚合依赖尚未装配");
        }
        try {
            String requestId = UUID.randomUUID().toString();
            Map<Long, ReportEmployeeDimensionSource> dimensions = employeeDimensions(
                    employeeGateway, employees, value, requesterId);
            if (departments.isEmpty()) {
                departments = departmentIds(dimensions);
            }
            List<Long> resolvedDepartments = departments;
            if (dimensions.values().stream().anyMatch(item -> !resolvedDepartments.contains(item.departmentId()))) {
                return invalidHr(month, resolvedDepartments, "HR 概览员工与授权部门范围不一致");
            }
            List<Long> activeEmployees = dimensions.values().stream()
                    .filter(item -> ACTIVE_STATUSES.contains(item.employmentStatus()))
                    .map(ReportEmployeeDimensionSource::employeeId).toList();
            Map<Long, ConfirmedMonthlySummary> attendance = attendance(activeEmployees, month);
            if (attendance.size() != activeEmployees.size()) {
                return invalidHr(month, resolvedDepartments, "HR 概览存在缺失或未确认的考勤月报");
            }
            ReportDepartureStatisticsResult departures = departureGateway.query(
                    new ReportDepartureStatisticsQuery(month, resolvedDepartments, requesterId, requestId));
            int pending = approvalGateway.countPending(requesterId, requestId);
            if (departures == null || departures.effectiveDepartureCount() < 0 || pending < 0) {
                return invalidHr(month, resolvedDepartments, "HR 概览跨模块统计结果不合法");
            }

            Map<String, BigDecimal> metrics = new LinkedHashMap<>();
            metrics.put("ACTIVE_EMPLOYEE_COUNT", decimal(activeEmployees.size()));
            metrics.put("PROBATION_COUNT", decimal(dimensions.values().stream()
                    .filter(item -> "PROBATION".equals(item.employmentStatus())).count()));
            metrics.put("NEW_EMPLOYEE_COUNT", decimal(dimensions.values().stream()
                    .filter(item -> !item.entryDate().isBefore(value.atDay(1))
                            && !item.entryDate().isAfter(value.atEndOfMonth())).count()));
            metrics.put("LEAVE_EMPLOYEE_COUNT", decimal(departures.effectiveDepartureCount()));
            metrics.put("PENDING_APPROVAL_COUNT", decimal(pending));
            metrics.put("ATTENDANCE_ANOMALY_COUNT", decimal(attendance.values().stream()
                    .filter(this::hasAttendanceAnomaly).count()));
            return new ReportQualityResponse<>(new HrDashboardData(month, Map.copyOf(metrics)), "VALID",
                    LocalDateTime.now(), issueCount(month, resolvedDepartments), false, null);
        } catch (RuntimeException exception) {
            return invalidHr(month, departments, "HR 概览实时聚合失败");
        }
    }

    @Override
    public ReportQualityResponse<List<DepartmentDashboardRow>> department(String month,
                                                                           List<Long> employeeIds,
                                                                           List<Long> departmentIds,
                                                                           Long requesterId) {
        return department(month, employeeIds, departmentIds, requesterId, null);
    }

    private ReportQualityResponse<List<DepartmentDashboardRow>> department(
            String month, List<Long> employeeIds, List<Long> departmentIds, Long requesterId,
            Map<Long, ReportEmployeeDimensionSource> preparedDimensions) {
        YearMonth value = parseMonth(month);
        List<Long> employees;
        List<Long> departments;
        try {
            employees = normalizedScope(employeeIds);
            departments = normalizedScope(departmentIds);
        } catch (IllegalArgumentException exception) {
            return invalidDepartment(month, List.of(), "部门仪表盘数据范围不合法");
        }
        if (!departments.isEmpty()) {
            List<ReportDeptMonthlySummary> sources = departmentMapper.selectList(
                    new LambdaQueryWrapper<ReportDeptMonthlySummary>()
                            .eq(ReportDeptMonthlySummary::getSummaryMonth, month)
                            .in(ReportDeptMonthlySummary::getDepartmentId, departments)
                            .orderByAsc(ReportDeptMonthlySummary::getDepartmentId));
            if (sources.size() == departments.size() && sources.stream().allMatch(this::validStoredDepartment)) {
                LocalDateTime asOf = sources.stream().map(ReportDeptMonthlySummary::getQualityCheckedTime)
                        .max(LocalDateTime::compareTo).orElse(LocalDateTime.now());
                return new ReportQualityResponse<>(sources.stream().map(this::row).toList(), "VALID", asOf,
                        issueCount(month, departments), false, null);
            }
        }
        if (requesterId == null || requesterId <= 0) {
            return invalidDepartment(month, departments, "部门仪表盘缺少查询人上下文");
        }
        ReportEmployeeDimensionGateway employeeGateway = employeeGatewayProvider.getIfAvailable();
        if (employeeGateway == null) {
            return invalidDepartment(month, departments, "部门仪表盘实时聚合依赖尚未装配");
        }
        try {
            Map<Long, ReportEmployeeDimensionSource> allDimensions = preparedDimensions == null
                    ? employeeDimensions(employeeGateway, employees, value, requesterId)
                    : preparedDimensions;
            if (departments.isEmpty()) {
                departments = departmentIds(allDimensions);
            }
            if (departments.isEmpty()) {
                return new ReportQualityResponse<>(List.of(), "VALID", LocalDateTime.now(), 0, false, null);
            }
            List<Long> resolvedDepartments = departments;
            Map<Long, ReportEmployeeDimensionSource> scopedDimensions = new LinkedHashMap<>();
            allDimensions.forEach((employeeId, dimension) -> {
                if (resolvedDepartments.contains(dimension.departmentId())) {
                    scopedDimensions.put(employeeId, dimension);
                }
            });
            Map<Long, ReportEmployeeDimensionSource> dimensions = new LinkedHashMap<>();
            scopedDimensions.forEach((employeeId, dimension) -> {
                if (ACTIVE_STATUSES.contains(dimension.employmentStatus())) {
                    dimensions.put(employeeId, dimension);
                }
            });
            List<Long> activeEmployees = List.copyOf(dimensions.keySet());
            Map<Long, ConfirmedMonthlySummary> attendance = attendance(activeEmployees, month);
            if (attendance.size() != activeEmployees.size()
                    || attendance.values().stream().anyMatch(item -> !validDepartmentAttendance(item))) {
                return invalidDepartment(month, resolvedDepartments, "部门仪表盘存在缺失或不合法的考勤月报");
            }
            Map<Long, SalaryCostSource> salaryCosts = actualSalaryCosts(
                    List.copyOf(scopedDimensions.keySet()), month);
            if (!salaryCosts.isEmpty() && !salaryCosts.keySet().containsAll(activeEmployees)) {
                return invalidDepartment(month, resolvedDepartments, "部门仪表盘实际薪资成本仅完成部分员工，不能汇总");
            }
            List<DepartmentDashboardRow> rows = resolvedDepartments.stream().map(departmentId -> aggregateDepartment(
                    departmentId, month, dimensions, scopedDimensions, attendance, salaryCosts)).toList();
            return new ReportQualityResponse<>(rows, "VALID", LocalDateTime.now(),
                    issueCount(month, resolvedDepartments), false, null);
        } catch (RuntimeException exception) {
            return invalidDepartment(month, departments, "部门仪表盘实时聚合失败");
        }
    }

    @Override
    public ReportQualityResponse<PersonalDashboardData> personal(String month, Long employeeId) {
        YearMonth value = parseMonth(month);
        if (employeeId == null || employeeId <= 0) {
            throw new BusinessException(2_12_002, "个人仪表盘缺少有效员工上下文");
        }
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
    public ReportQualityResponse<DecisionDashboardData> decision(String month, List<Long> employeeIds,
                                                                  List<Long> departmentIds,
                                                                  Long requesterId) {
        Map<Long, ReportEmployeeDimensionSource> dimensions;
        try {
            ReportEmployeeDimensionGateway gateway = employeeGatewayProvider.getIfAvailable();
            if (gateway == null || requesterId == null || requesterId <= 0) {
                throw new IllegalStateException("决策看板员工维度查询依赖尚未装配");
            }
            dimensions = employeeDimensions(gateway, normalizedScope(employeeIds), parseMonth(month), requesterId);
        } catch (RuntimeException exception) {
            LOG.warn("Decision dashboard employee dimension query failed, requesterId={}, month={}, failureType={}",
                    requesterId, month, exception.getClass().getSimpleName());
            return new ReportQualityResponse<>(null, "INVALID", LocalDateTime.now(), 1, false,
                    "决策看板员工范围聚合失败");
        }
        ReportQualityResponse<List<DepartmentDashboardRow>> departments = department(
                month, employeeIds, departmentIds, requesterId, dimensions);
        if (!"VALID".equals(departments.dataQualityStatus())) {
            return new ReportQualityResponse<>(null, departments.dataQualityStatus(), departments.dataAsOf(),
                    departments.qualityIssueCount(), departments.fallbackUsed(), departments.qualityMessage());
        }
        List<DepartmentDashboardRow> rows = departments.data();
        List<Long> resolvedDepartmentIds = rows.stream().map(DepartmentDashboardRow::departmentId)
                .filter(Objects::nonNull).distinct().toList();
        BigDecimal total = totalActualCost(rows);
        long abnormalBatches;
        try {
            List<Long> decisionEmployees = dimensions.values().stream()
                    .filter(item -> resolvedDepartmentIds.contains(item.departmentId()))
                    .map(ReportEmployeeDimensionSource::employeeId).toList();
            abnormalBatches = salaryReportQueryService.countAbnormalBatches(SalaryReportQuery.builder()
                    .salaryMonth(month).caliber("ACTUAL").employeeIds(decisionEmployees).build());
        } catch (RuntimeException exception) {
            LOG.warn("Decision dashboard abnormal salary batch query failed, requesterId={}, month={}, failureType={}",
                    requesterId, month, exception.getClass().getSimpleName());
            return new ReportQualityResponse<>(null, "INVALID", LocalDateTime.now(),
                    Math.max(1, departments.qualityIssueCount()), false,
                    "决策看板异常薪资批次统计失败");
        }
        List<DecisionDashboardData.MonthlyTrendValue> salaryTrend = trend(
                month, resolvedDepartmentIds, true, rows, total);
        List<DecisionDashboardData.MonthlyTrendValue> employeeTrend = trend(
                month, resolvedDepartmentIds, false, rows, total);
        return new ReportQualityResponse<>(new DecisionDashboardData(month, "ACTUAL", total,
                abnormalBatches, rows, salaryTrend, employeeTrend), "VALID", departments.dataAsOf(),
                departments.qualityIssueCount(), false, null);
    }

    private Map<Long, ReportEmployeeDimensionSource> employeeDimensions(
            ReportEmployeeDimensionGateway gateway, List<Long> employeeIds,
            YearMonth month, Long requesterId) {
        Map<Long, ReportEmployeeDimensionSource> result = new LinkedHashMap<>();
        Set<Long> requested = new HashSet<>(employeeIds);
        for (int start = 0; start < employeeIds.size(); start += QUERY_CHUNK_SIZE) {
            List<Long> chunk = employeeIds.subList(start, Math.min(start + QUERY_CHUNK_SIZE, employeeIds.size()));
            List<ReportEmployeeDimensionSource> sources = gateway.query(new ReportEmployeeDimensionQuery(chunk,
                    EMPLOYEE_FIELDS, month.atEndOfMonth().atTime(23, 59, 59), requesterId));
            for (ReportEmployeeDimensionSource source
                    : sources == null ? List.<ReportEmployeeDimensionSource>of() : sources) {
                if (source == null || source.employeeId() == null || !requested.contains(source.employeeId())
                        || source.departmentId() == null || source.employmentStatus() == null
                        || source.entryDate() == null
                        || result.putIfAbsent(source.employeeId(), source) != null) {
                    throw new IllegalStateException("员工统计摘要不完整、越权或重复");
                }
            }
        }
        if (result.size() != employeeIds.size()) {
            throw new IllegalStateException("员工统计摘要存在缺失");
        }
        LocalDateTime effectiveTime = month.atEndOfMonth().atTime(23, 59, 59);
        result.entrySet().removeIf(entry -> !ReportHistoricalEmployeePolicy.eligibleAt(
                entry.getValue(), effectiveTime));
        return result;
    }

    private Map<Long, ConfirmedMonthlySummary> attendance(List<Long> employeeIds, String month) {
        Map<Long, ConfirmedMonthlySummary> result = new LinkedHashMap<>();
        Set<Long> requested = new HashSet<>(employeeIds);
        for (int start = 0; start < employeeIds.size(); start += QUERY_CHUNK_SIZE) {
            ConfirmedMonthlySummaryQuery query = new ConfirmedMonthlySummaryQuery();
            query.setSummaryMonth(month);
            query.setEmployeeIds(employeeIds.subList(start, Math.min(start + QUERY_CHUNK_SIZE, employeeIds.size())));
            List<ConfirmedMonthlySummary> sources = attendanceService.queryConfirmed(query);
            for (ConfirmedMonthlySummary source
                    : sources == null ? List.<ConfirmedMonthlySummary>of() : sources) {
                if (!validAttendance(source, requested, month)
                        || result.putIfAbsent(source.getEmployeeId(), source) != null) {
                    throw new IllegalStateException("HR 概览考勤来源不完整、越权或重复");
                }
            }
        }
        return result;
    }

    private boolean validAttendance(ConfirmedMonthlySummary source, Set<Long> requested, String month) {
        return source != null && source.getEmployeeId() != null && requested.contains(source.getEmployeeId())
                && month.equals(source.getSummaryMonth())
                && Set.of("CONFIRMED", "LOCKED").contains(source.getStatus())
                && source.getLateCount() != null && source.getLateCount() >= 0
                && source.getEarlyLeaveCount() != null && source.getEarlyLeaveCount() >= 0
                && source.getAbsenceDays() != null && source.getAbsenceDays().signum() >= 0;
    }

    private boolean hasAttendanceAnomaly(ConfirmedMonthlySummary source) {
        return source.getLateCount() > 0 || source.getEarlyLeaveCount() > 0
                || source.getAbsenceDays().signum() > 0;
    }

    private List<Long> normalizedScope(List<Long> source) {
        if (source == null || source.isEmpty()) return List.of();
        if (source.stream().anyMatch(value -> value == null || value <= 0)) {
            throw new IllegalArgumentException("统计范围不合法");
        }
        LinkedHashSet<Long> values = new LinkedHashSet<>(source);
        if (values.size() != source.size()) throw new IllegalArgumentException("统计范围不能重复");
        return List.copyOf(values);
    }

    private List<Long> departmentIds(Map<Long, ReportEmployeeDimensionSource> dimensions) {
        return dimensions.values().stream().map(ReportEmployeeDimensionSource::departmentId)
                .filter(Objects::nonNull).distinct().sorted().toList();
    }

    private ReportQualityResponse<HrDashboardData> invalidHr(String month, List<Long> departmentIds,
                                                               String message) {
        int issues = issueCount(month, departmentIds);
        return new ReportQualityResponse<>(null, "INVALID", LocalDateTime.now(), Math.max(1, issues),
                false, message);
    }

    private ReportQualityResponse<List<DepartmentDashboardRow>> invalidDepartment(
            String month, List<Long> departmentIds, String message) {
        int issues = issueCount(month, departmentIds);
        return new ReportQualityResponse<>(null, "INVALID", LocalDateTime.now(), Math.max(1, issues),
                false, message);
    }

    private BigDecimal decimal(long value) {
        return BigDecimal.valueOf(value);
    }

    private List<DecisionDashboardData.MonthlyTrendValue> trend(
            String month, List<Long> departments, boolean salary,
            List<DepartmentDashboardRow> currentRows, BigDecimal currentTotal) {
        if (departments == null || departments.isEmpty()) return List.of();
        YearMonth end = parseMonth(month);
        String start = end.minusMonths(11).toString();
        String historicalEnd = end.minusMonths(1).toString();
        List<ReportDeptMonthlySummary> sources = departmentMapper.selectList(
                new LambdaQueryWrapper<ReportDeptMonthlySummary>()
                        .in(ReportDeptMonthlySummary::getDepartmentId, departments)
                        .between(ReportDeptMonthlySummary::getSummaryMonth, start, historicalEnd)
                        .eq(ReportDeptMonthlySummary::getQualityStatus, "VALID")
                        .orderByAsc(ReportDeptMonthlySummary::getSummaryMonth,
                                ReportDeptMonthlySummary::getDepartmentId));
        Map<String, List<ReportDeptMonthlySummary>> grouped = sources.stream().collect(
                java.util.stream.Collectors.groupingBy(ReportDeptMonthlySummary::getSummaryMonth));
        Map<String, BigDecimal> values = new TreeMap<>();
        grouped.forEach((sourceMonth, monthRows) -> {
            if (monthRows.size() != new LinkedHashSet<>(departments).size()
                    || monthRows.stream().anyMatch(item -> !validStoredDepartment(item))) return;
            if (salary) {
                if (monthRows.stream().anyMatch(item -> item.getEmployeeCount() > 0
                        && item.getSalaryCost() == null)) {
                    return;
                }
                List<ReportDeptMonthlySummary> applicable = monthRows.stream()
                        .filter(item -> item.getSalaryCost() != null).toList();
                if (applicable.isEmpty()) return;
                values.put(sourceMonth, applicable.stream().map(ReportDeptMonthlySummary::getSalaryCost)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
            } else {
                values.put(sourceMonth, monthRows.stream().map(ReportDeptMonthlySummary::getEmployeeCount)
                        .map(BigDecimal::valueOf).reduce(BigDecimal.ZERO, BigDecimal::add));
            }
        });
        if (salary) {
            if (currentTotal != null) values.put(month, currentTotal);
        } else {
            values.put(month, currentRows.stream().map(DepartmentDashboardRow::employeeCount)
                    .map(BigDecimal::valueOf).reduce(BigDecimal.ZERO, BigDecimal::add));
        }
        return values.entrySet().stream().map(entry ->
                new DecisionDashboardData.MonthlyTrendValue(entry.getKey(), entry.getValue())).toList();
    }

    private boolean validStoredDepartment(ReportDeptMonthlySummary item) {
        if (item == null || !"VALID".equals(item.getQualityStatus()) || item.getDepartmentId() == null
                || item.getSummaryMonth() == null || item.getEmployeeCount() == null || item.getEmployeeCount() < 0
                || item.getLateCount() == null || item.getLateCount() < 0
                || item.getLeaveRequestEmployeeCount() == null || item.getLeaveRequestEmployeeCount() < 0
                || item.getEarlyLeaveCount() == null || item.getEarlyLeaveCount() < 0
                || negative(item.getAbsenceDays()) || negative(item.getOvertimeHours())
                || item.getQualityCheckedTime() == null) return false;
        if (item.getAttendanceRate() != null && (item.getAttendanceRate().signum() < 0
                || item.getAttendanceRate().compareTo(BigDecimal.ONE) > 0)) return false;
        if (negative(item.getSalaryCost()) || negative(item.getAvgSalary())) return false;
        return (item.getSalaryCost() == null) == (item.getAvgSalary() == null);
    }

    private boolean validDepartmentAttendance(ConfirmedMonthlySummary item) {
        return item.getWorkDays() != null && item.getWorkDays().signum() >= 0
                && item.getActualWorkDays() != null && item.getActualWorkDays().signum() >= 0
                && item.getLeaveDays() != null && item.getLeaveDays().signum() >= 0
                && item.getOvertimeHours() != null && item.getOvertimeHours().signum() >= 0;
    }

    private Map<Long, SalaryCostSource> actualSalaryCosts(List<Long> employeeIds, String month) {
        if (employeeIds.isEmpty()) return Map.of();
        Set<Long> requested = new HashSet<>(employeeIds);
        Map<Long, SalaryCostSource> result = new LinkedHashMap<>();
        List<SalaryCostSource> sources = salaryReportQueryService.queryCostSources(SalaryReportQuery.builder()
                .salaryMonth(month).caliber("ACTUAL").employeeIds(employeeIds).build());
        for (SalaryCostSource source : sources == null ? List.<SalaryCostSource>of() : sources) {
            if (source == null || source.getEmployeeId() == null || !requested.contains(source.getEmployeeId())
                    || !month.equals(source.getSalaryMonth())
                    || !Set.of("PAID", "LOCKED").contains(source.getBatchStatus())
                    || source.getGrossSalary() == null || source.getGrossSalary().signum() < 0
                    || result.putIfAbsent(source.getEmployeeId(), source) != null) {
                throw new IllegalStateException("实际薪资成本来源不完整、越权或重复");
            }
        }
        return result;
    }

    private DepartmentDashboardRow aggregateDepartment(
            Long departmentId, String month,
            Map<Long, ReportEmployeeDimensionSource> activeDimensions,
            Map<Long, ReportEmployeeDimensionSource> scopedDimensions,
            Map<Long, ConfirmedMonthlySummary> attendance,
            Map<Long, SalaryCostSource> salaryCosts) {
        List<Long> employees = activeDimensions.values().stream()
                .filter(item -> departmentId.equals(item.departmentId()))
                .map(ReportEmployeeDimensionSource::employeeId).toList();
        List<ConfirmedMonthlySummary> summaries = employees.stream().map(attendance::get).toList();
        BigDecimal workDays = summaries.stream().map(ConfirmedMonthlySummary::getWorkDays)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal actualDays = summaries.stream().map(ConfirmedMonthlySummary::getActualWorkDays)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal attendanceRate = workDays.signum() == 0 ? null
                : actualDays.divide(workDays, 4, RoundingMode.HALF_UP);
        int lateEmployees = Math.toIntExact(summaries.stream().filter(item -> item.getLateCount() > 0).count());
        int leaveEmployees = Math.toIntExact(summaries.stream()
                .filter(item -> item.getLeaveDays().signum() > 0).count());
        int earlyLeaveEmployees = Math.toIntExact(summaries.stream()
                .filter(item -> item.getEarlyLeaveCount() > 0).count());
        BigDecimal absenceDays = summaries.stream().map(ConfirmedMonthlySummary::getAbsenceDays)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal overtimeHours = summaries.stream().map(ConfirmedMonthlySummary::getOvertimeHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal salaryCost = null;
        BigDecimal averageSalary = null;
        List<Long> paidEmployees = salaryCosts.keySet().stream()
                .filter(employeeId -> departmentId.equals(scopedDimensions.get(employeeId).departmentId()))
                .toList();
        if (!paidEmployees.isEmpty()) {
            salaryCost = paidEmployees.stream().map(salaryCosts::get).map(SalaryCostSource::getGrossSalary)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            averageSalary = salaryCost.divide(BigDecimal.valueOf(paidEmployees.size()), 2, RoundingMode.HALF_UP);
        }
        return new DepartmentDashboardRow(departmentId, month, employees.size(), attendanceRate,
                lateEmployees, leaveEmployees, earlyLeaveEmployees, absenceDays, overtimeHours,
                salaryCost, averageSalary, "ACTUAL", "VALID");
    }

    private BigDecimal totalActualCost(List<DepartmentDashboardRow> rows) {
        if (rows.stream().anyMatch(item -> item.employeeCount() > 0 && item.salaryCost() == null)) return null;
        List<DepartmentDashboardRow> applicable = rows.stream()
                .filter(item -> item.salaryCost() != null).toList();
        if (applicable.isEmpty()) return null;
        return applicable.stream().map(DepartmentDashboardRow::salaryCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean negative(BigDecimal value) {
        return value != null && value.signum() < 0;
    }

    private DepartmentDashboardRow row(ReportDeptMonthlySummary item) {
        return new DepartmentDashboardRow(item.getDepartmentId(), item.getSummaryMonth(), item.getEmployeeCount(),
                item.getAttendanceRate(), item.getLateCount(), item.getLeaveRequestEmployeeCount(),
                item.getEarlyLeaveCount(), item.getAbsenceDays(), item.getOvertimeHours(), item.getSalaryCost(),
                item.getAvgSalary(), "ACTUAL", item.getQualityStatus());
    }

    private int issueCount(String month, List<Long> departmentIds) {
        if (departmentIds != null && departmentIds.isEmpty()) return 0;
        LambdaQueryWrapper<ReportDataQualityIssue> query = new LambdaQueryWrapper<ReportDataQualityIssue>()
                .eq(ReportDataQualityIssue::getSummaryMonth, month)
                .eq(ReportDataQualityIssue::getStatus, "OPEN")
                .eq(ReportDataQualityIssue::getSeverity, "ERROR");
        if (departmentIds != null && !departmentIds.isEmpty()) query.in(ReportDataQualityIssue::getDepartmentId, departmentIds);
        return Math.toIntExact(issueMapper.selectCount(query));
    }

    private YearMonth parseMonth(String value) {
        try {
            return YearMonth.parse(value);
        } catch (DateTimeParseException | NullPointerException exception) {
            throw new BusinessException(2_12_002, "报表统计月份格式不合法");
        }
    }
}
