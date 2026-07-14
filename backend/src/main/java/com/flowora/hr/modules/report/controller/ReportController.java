package com.flowora.hr.modules.report.controller;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.report.dto.CreateReportExportCommand;
import com.flowora.hr.modules.report.integration.ReportCurrentUserGateway;
import com.flowora.hr.modules.report.service.ReportDashboardService;
import com.flowora.hr.modules.report.service.ReportDataQualityIssueService;
import com.flowora.hr.modules.report.service.ReportDataQualityQueryService;
import com.flowora.hr.modules.report.service.ReportExportQueryService;
import com.flowora.hr.modules.report.service.ReportExportTaskService;
import com.flowora.hr.modules.report.service.ReportInteractiveQueryService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportDashboardService dashboardService;
    private final ReportInteractiveQueryService interactiveQueryService;
    private final ReportExportTaskService exportTaskService;
    private final ReportExportQueryService exportQueryService;
    private final ReportDataQualityQueryService qualityQueryService;
    private final ReportDataQualityIssueService qualityIssueService;
    private final ObjectProvider<ReportCurrentUserGateway> currentUserProvider;

    public ReportController(ReportDashboardService dashboardService,
                            ReportInteractiveQueryService interactiveQueryService,
                            ReportExportTaskService exportTaskService,
                            ReportExportQueryService exportQueryService,
                            ReportDataQualityQueryService qualityQueryService,
                            ReportDataQualityIssueService qualityIssueService,
                            ObjectProvider<ReportCurrentUserGateway> currentUserProvider) {
        this.dashboardService = dashboardService;
        this.interactiveQueryService = interactiveQueryService;
        this.exportTaskService = exportTaskService;
        this.exportQueryService = exportQueryService;
        this.qualityQueryService = qualityQueryService;
        this.qualityIssueService = qualityIssueService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/dashboard/hr")
    @PreAuthorize("hasAuthority('report:hr:view')")
    public Result<?> hrDashboard(@RequestParam String month) {
        return Result.success(dashboardService.hr(month));
    }

    @GetMapping("/dashboard/department")
    @PreAuthorize("hasAuthority('report:dept:view')")
    public Result<?> departmentDashboard(@RequestParam String month,
                                         @RequestParam(required = false) List<Long> departmentIds) {
        List<Long> scope = current().resolveDepartmentScope("report:dept:view", safe(departmentIds));
        return Result.success(dashboardService.department(month, scope));
    }

    @GetMapping("/dashboard/personal")
    @PreAuthorize("hasAuthority('report:personal:view')")
    public Result<?> personalDashboard(@RequestParam String month) {
        return Result.success(dashboardService.personal(month, current().currentEmployeeId()));
    }

    @GetMapping("/dashboard/decision")
    @PreAuthorize("hasAuthority('report:decision:view')")
    public Result<?> decisionDashboard(@RequestParam String month,
                                       @RequestParam(required = false) List<Long> departmentIds) {
        List<Long> scope = current().resolveDepartmentScope("report:decision:view", safe(departmentIds));
        return Result.success(dashboardService.decision(month, scope));
    }

    @GetMapping("/attendance/monthly")
    @PreAuthorize("hasAnyAuthority('report:hr:view','report:attendance:export')")
    public Result<?> attendance(@RequestParam String month,
                                @RequestParam(required = false) List<Long> employeeIds,
                                @RequestParam(defaultValue = "1") long page,
                                @RequestParam(defaultValue = "20") long size) {
        Map<String, Object> params = params(month, current().resolveEmployeeScope(
                "report:hr:view", safe(employeeIds)), null);
        return Result.success(interactiveQueryService.query("ATTENDANCE_MONTHLY", params,
                current().currentUserId(), page, size));
    }

    @GetMapping("/salary/cost")
    @PreAuthorize("hasAnyAuthority('report:decision:view','report:salary:export')")
    public Result<?> salaryCost(@RequestParam String month, @RequestParam String caliber,
                                @RequestParam(required = false) List<Long> employeeIds,
                                @RequestParam(defaultValue = "1") long page,
                                @RequestParam(defaultValue = "20") long size) {
        Map<String, Object> params = params(month, current().resolveEmployeeScope(
                "report:decision:view", safe(employeeIds)), caliber);
        return Result.success(interactiveQueryService.query("COST_ANALYSIS", params,
                current().currentUserId(), page, size));
    }

    @GetMapping("/salary/details")
    @PreAuthorize("hasAuthority('report:salary:export')")
    public Result<?> salaryDetails(@RequestParam String month, @RequestParam String caliber,
                                   @RequestParam(required = false) List<Long> employeeIds,
                                   @RequestParam(defaultValue = "1") long page,
                                   @RequestParam(defaultValue = "20") long size) {
        Map<String, Object> params = params(month, current().resolveEmployeeScope(
                "report:salary:export", safe(employeeIds)), caliber);
        return Result.success(interactiveQueryService.query("SALARY_DETAIL", params,
                current().currentUserId(), page, size));
    }

    @GetMapping("/data-quality/issues")
    @PreAuthorize("hasAuthority('report:data-quality:view')")
    public Result<?> qualityIssues(@RequestParam String month, @RequestParam(required = false) String domain,
                                   @RequestParam(required = false) String status,
                                   @RequestParam(required = false) List<Long> departmentIds,
                                   @RequestParam(defaultValue = "1") long page,
                                   @RequestParam(defaultValue = "20") long size) {
        List<Long> scope = current().resolveDepartmentScope("report:data-quality:view", safe(departmentIds));
        return Result.success(qualityQueryService.page(month, domain, status, scope, page, size));
    }

    @PostMapping("/data-quality/issues/{id}/ignore")
    @PreAuthorize("hasAuthority('report:data-quality:view')")
    public Result<?> ignoreIssue(@PathVariable Long id, @RequestBody IgnoreIssueRequest request) {
        if (!current().canManageQualityIssue(id)) throw forbidden();
        qualityIssueService.ignore(id, request.reason(), current().currentUserId(), LocalDateTime.now());
        return Result.success(null);
    }

    @PostMapping("/exports")
    @PreAuthorize("hasAnyAuthority('report:attendance:export','report:salary:export','report:hr:view','report:decision:view')")
    public Result<?> createExport(@RequestBody CreateReportExportRequest input) {
        String permission = exportPermission(input.reportType());
        Map<String, Object> query = new LinkedHashMap<>(input.queryParams() == null ? Map.of() : input.queryParams());
        List<Long> requested = numbers(query.get("employeeIds"));
        query.put("employeeIds", current().resolveEmployeeScope(permission, requested));
        var task = exportTaskService.create(new CreateReportExportCommand(input.reportType(),
                current().currentUserId(), input.requestId(), query));
        return Result.success(exportQueryService.get(task.getId()));
    }

    @GetMapping("/exports/{id}")
    public Result<?> export(@PathVariable Long id) {
        requireTask(id);
        return Result.success(exportQueryService.get(id));
    }

    @PostMapping("/exports/{id}/retry")
    public Result<?> retry(@PathVariable Long id) {
        requireTask(id);
        exportTaskService.retry(id, LocalDateTime.now());
        return Result.success(exportQueryService.get(id));
    }

    private Map<String, Object> params(String month, List<Long> employeeIds, String caliber) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("month", month);
        values.put("employeeIds", employeeIds);
        if (caliber != null) values.put("caliber", caliber);
        return values;
    }

    private List<Long> numbers(Object value) {
        if (value == null) return List.of();
        if (!(value instanceof List<?> values)) throw new BusinessException(2_12_002, "员工范围格式不合法");
        List<Long> result = new ArrayList<>();
        for (Object item : values) {
            if (!(item instanceof Number number)) throw new BusinessException(2_12_002, "员工范围格式不合法");
            result.add(number.longValue());
        }
        return result;
    }

    private String exportPermission(String type) {
        return switch (type) {
            case "SALARY_DETAIL", "SALARY_BANK_PAYMENT", "COST_ANALYSIS" -> "report:salary:export";
            case "HR_OVERVIEW" -> "report:hr:view";
            default -> "report:attendance:export";
        };
    }

    private List<Long> safe(List<Long> values) {
        return values == null ? List.of() : values;
    }

    private ReportCurrentUserGateway current() {
        ReportCurrentUserGateway gateway = currentUserProvider.getIfAvailable();
        if (gateway == null) throw new BusinessException(2_01_001, "当前用户上下文尚未装配");
        return gateway;
    }

    private void requireTask(Long taskId) {
        if (!current().canAccessExportTask(taskId)) throw forbidden();
    }

    private BusinessException forbidden() {
        return new BusinessException(2_12_002, "无权访问该报表对象");
    }

    public record IgnoreIssueRequest(String reason) { }
    public record CreateReportExportRequest(String reportType, String requestId,
                                            Map<String, Object> queryParams) { }
}
