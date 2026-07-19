package com.flowora.hr.modules.report.service.impl;

import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummaryQuery;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryQueryService;
import com.flowora.hr.modules.report.dto.AttendanceQualitySource;
import com.flowora.hr.modules.report.dto.DataQualityViolation;
import com.flowora.hr.modules.report.dto.DataQualitySubject;
import com.flowora.hr.modules.report.dto.ReportExportPayload;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionGateway;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionQuery;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionSource;
import com.flowora.hr.modules.report.integration.ReportOrganizationGateway;
import com.flowora.hr.modules.report.service.ReportDataQualityValidator;
import com.flowora.hr.modules.report.service.ReportExportDataProvider;
import com.flowora.hr.modules.report.service.ReportHistoricalEmployeePolicy;
import com.flowora.hr.modules.report.service.ReportQueryParameterParser;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class AttendanceMonthlyExportDataProvider implements ReportExportDataProvider {
    private static final int EMPLOYEE_QUERY_CHUNK_SIZE = 500;
    private static final Set<String> EMPLOYEE_FIELDS = Set.of(
            "employeeNo", "name", "departmentId", "employmentStatus", "entryDate", "version");

    private final AttendanceMonthlySummaryQueryService attendanceService;
    private final ObjectProvider<ReportEmployeeDimensionGateway> employeeGatewayProvider;
    private final ObjectProvider<ReportOrganizationGateway> organizationGatewayProvider;
    private final ReportDataQualityValidator qualityValidator;
    private final ReportQueryParameterParser parser;

    public AttendanceMonthlyExportDataProvider(AttendanceMonthlySummaryQueryService attendanceService,
                                               ObjectProvider<ReportEmployeeDimensionGateway> employeeGatewayProvider,
                                               ObjectProvider<ReportOrganizationGateway> organizationGatewayProvider,
                                               ReportDataQualityValidator qualityValidator,
                                               ReportQueryParameterParser parser) {
        this.attendanceService = attendanceService;
        this.employeeGatewayProvider = employeeGatewayProvider;
        this.organizationGatewayProvider = organizationGatewayProvider;
        this.qualityValidator = qualityValidator;
        this.parser = parser;
    }

    @Override
    public boolean supports(String reportType) {
        return "ATTENDANCE_MONTHLY".equals(reportType);
    }

    @Override
    public ReportExportPayload load(ReportExportTask task, Map<String, Object> queryParams) {
        String month = parser.month(queryParams);
        List<Long> authorizedEmployeeIds = parser.employeeIds(queryParams);
        ReportEmployeeDimensionGateway employeeGateway = employeeGatewayProvider.getIfAvailable();
        if (employeeGateway == null) throw new IllegalStateException("员工摘要查询契约尚未装配");
        List<ReportEmployeeDimensionSource> dimensions = queryDimensions(
                employeeGateway, authorizedEmployeeIds, month, task.getRequesterId());
        List<DataQualityViolation> violations = new ArrayList<>();
        Map<Long, ReportEmployeeDimensionSource> authorizedDimensions = indexDimensions(
                dimensions, new HashSet<>(authorizedEmployeeIds), violations);
        java.time.LocalDateTime effectiveTime = YearMonth.parse(month).atEndOfMonth().atTime(23, 59, 59);
        List<Long> employeeIds = authorizedEmployeeIds.stream()
                .filter(employeeId -> ReportHistoricalEmployeePolicy.eligibleAt(
                        authorizedDimensions.get(employeeId), effectiveTime))
                .toList();
        Map<Long, ReportEmployeeDimensionSource> dimensionByEmployee = new LinkedHashMap<>();
        employeeIds.forEach(employeeId -> dimensionByEmployee.put(
                employeeId, authorizedDimensions.get(employeeId)));
        ConfirmedMonthlySummaryQuery query = new ConfirmedMonthlySummaryQuery();
        query.setSummaryMonth(month);
        query.setEmployeeIds(employeeIds);
        List<ConfirmedMonthlySummary> queriedSummaries = attendanceService.queryConfirmed(query);
        List<ConfirmedMonthlySummary> summaries = queriedSummaries == null ? List.of() : queriedSummaries;
        Map<Long, ConfirmedMonthlySummary> summaryByEmployee = new HashMap<>();
        for (ConfirmedMonthlySummary summary : summaries) {
            if (summaryByEmployee.putIfAbsent(summary.getEmployeeId(), summary) != null) {
                violations.add(violation(summary.getSourceId(), dimensionByEmployee.get(summary.getEmployeeId()),
                        "DUPLICATE_SOURCE", "员工存在重复考勤月报"));
            }
        }
        for (Long employeeId : authorizedEmployeeIds) {
            if (!authorizedDimensions.containsKey(employeeId)) {
                violations.add(new DataQualityViolation("EMPLOYEE", "EMPLOYEE_SUMMARY", employeeId,
                        null, "REQUIRED_ASSOCIATION", "ERROR", "员工摘要缺失"));
            }
        }
        for (Long employeeId : employeeIds) {
            if (!summaryByEmployee.containsKey(employeeId)) {
                ReportEmployeeDimensionSource dimension = dimensionByEmployee.get(employeeId);
                violations.add(new DataQualityViolation("ATTENDANCE", "ATT_MONTHLY_SUMMARY_MISSING", employeeId,
                        dimension == null ? null : dimension.departmentId(), "REQUIRED_ASSOCIATION", "ERROR",
                        "员工缺少已确认考勤月报"));
            }
        }
        List<AttendanceQualitySource> qualitySources = summaries.stream().map(summary -> {
            ReportEmployeeDimensionSource dimension = dimensionByEmployee.get(summary.getEmployeeId());
            return new AttendanceQualitySource(summary.getSourceId(), summary.getEmployeeId(),
                    dimension == null ? null : dimension.departmentId(), summary.getSummaryMonth(),
                    summary.getStatus(), summary.getWorkDays(), summary.getActualWorkDays(), summary.getLateCount(),
                    summary.getEarlyLeaveCount(), summary.getAbsenceDays(), summary.getOvertimeHours());
        }).toList();
        violations.addAll(qualityValidator.validateAttendanceSources(month, qualitySources).violations());
        Map<Long, String> departmentNames = departmentNames(dimensionByEmployee, month, task.getRequesterId());
        List<List<?>> rows = summaries.stream().<List<?>>map(summary -> {
            ReportEmployeeDimensionSource dimension = dimensionByEmployee.get(summary.getEmployeeId());
            Long departmentId = dimension == null ? null : dimension.departmentId();
            return java.util.Arrays.asList(summary.getEmployeeId(), dimension == null ? null : dimension.employeeNo(),
                    dimension == null ? null : dimension.name(), departmentId,
                    departmentNames.get(departmentId), summary.getSummaryMonth(), summary.getStatus(),
                    summary.getWorkDays(), summary.getActualWorkDays(), summary.getLateCount(),
                    summary.getLateMinutes(), summary.getEarlyLeaveCount(), summary.getEarlyLeaveMinutes(),
                    summary.getAbsenceDays(), summary.getLeaveDays(), summary.getOvertimeHours());
        }).toList();
        List<DataQualitySubject> subjects = new ArrayList<>();
        employeeIds.forEach(employeeId -> {
            subjects.add(new DataQualitySubject("EMPLOYEE", "EMPLOYEE_SUMMARY", employeeId));
            subjects.add(new DataQualitySubject("ATTENDANCE", "ATT_MONTHLY_SUMMARY_MISSING", employeeId));
        });
        summaries.forEach(summary -> subjects.add(new DataQualitySubject(
                "ATTENDANCE", "ATT_MONTHLY_SUMMARY", summary.getSourceId())));
        return new ReportExportPayload("考勤月报-" + month + ".xlsx", "考勤月报",
                List.of("员工ID", "工号", "姓名", "部门ID", "部门", "月份", "状态", "应出勤天数",
                        "实际出勤天数", "迟到次数", "迟到分钟", "早退次数", "早退分钟", "旷工天数",
                        "请假天数", "加班小时"), rows, violations, subjects);
    }

    private List<ReportEmployeeDimensionSource> queryDimensions(
            ReportEmployeeDimensionGateway gateway, List<Long> employeeIds, String month, Long requesterId) {
        List<ReportEmployeeDimensionSource> result = new ArrayList<>();
        for (int start = 0; start < employeeIds.size(); start += EMPLOYEE_QUERY_CHUNK_SIZE) {
            List<Long> chunk = employeeIds.subList(
                    start, Math.min(start + EMPLOYEE_QUERY_CHUNK_SIZE, employeeIds.size()));
            List<ReportEmployeeDimensionSource> sources = gateway.query(new ReportEmployeeDimensionQuery(
                    chunk, EMPLOYEE_FIELDS, YearMonth.parse(month).atEndOfMonth().atTime(23, 59, 59), requesterId));
            if (sources != null) result.addAll(sources);
        }
        return result;
    }

    private Map<Long, ReportEmployeeDimensionSource> indexDimensions(
            List<ReportEmployeeDimensionSource> sources, Set<Long> requested,
            List<DataQualityViolation> violations) {
        Map<Long, ReportEmployeeDimensionSource> result = new LinkedHashMap<>();
        for (ReportEmployeeDimensionSource source : sources == null ? List.<ReportEmployeeDimensionSource>of() : sources) {
            if (source == null || source.employeeId() == null) continue;
            if (!requested.contains(source.employeeId())) {
                throw new IllegalStateException("员工摘要查询返回了授权范围外记录");
            }
            if (result.putIfAbsent(source.employeeId(), source) != null) {
                violations.add(new DataQualityViolation("EMPLOYEE", "EMPLOYEE_SUMMARY", source.employeeId(),
                        source.departmentId(), "DUPLICATE_SOURCE", "ERROR", "员工摘要重复"));
            }
        }
        return result;
    }

    private Map<Long, String> departmentNames(Map<Long, ReportEmployeeDimensionSource> dimensions,
                                               String month, Long requesterId) {
        ReportOrganizationGateway gateway = organizationGatewayProvider.getIfAvailable();
        if (gateway == null) throw new IllegalStateException("组织架构查询契约尚未装配");
        Set<Long> departmentIds = new HashSet<>();
        dimensions.values().stream().map(ReportEmployeeDimensionSource::departmentId)
                .filter(java.util.Objects::nonNull).forEach(departmentIds::add);
        return gateway.departmentNames(departmentIds,
                YearMonth.parse(month).atEndOfMonth().atTime(23, 59, 59), requesterId);
    }

    private DataQualityViolation violation(Long sourceId, ReportEmployeeDimensionSource dimension,
                                           String rule, String message) {
        return new DataQualityViolation("ATTENDANCE", "ATT_MONTHLY_SUMMARY", sourceId,
                dimension == null ? null : dimension.departmentId(), rule, "ERROR", message);
    }
}
