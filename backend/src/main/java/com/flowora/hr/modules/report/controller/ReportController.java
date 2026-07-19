package com.flowora.hr.modules.report.controller;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.report.dto.CreateReportExportCommand;
import com.flowora.hr.modules.report.integration.ReportCurrentUserGateway;
import com.flowora.hr.modules.report.integration.ReportExportAuthorizationGateway;
import com.flowora.hr.modules.report.service.ReportDashboardService;
import com.flowora.hr.modules.report.service.ReportDataQualityIssueService;
import com.flowora.hr.modules.report.service.ReportDataQualityQueryService;
import com.flowora.hr.modules.report.service.ReportExportQueryService;
import com.flowora.hr.modules.report.service.ReportExportTaskService;
import com.flowora.hr.modules.report.service.ReportInteractiveQueryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.YearMonth;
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
    private final ObjectProvider<ReportExportAuthorizationGateway> exportAuthorizationProvider;

    public ReportController(ReportDashboardService dashboardService,
                            ReportInteractiveQueryService interactiveQueryService,
                            ReportExportTaskService exportTaskService,
                            ReportExportQueryService exportQueryService,
                            ReportDataQualityQueryService qualityQueryService,
                            ReportDataQualityIssueService qualityIssueService,
                            ObjectProvider<ReportCurrentUserGateway> currentUserProvider,
                            ObjectProvider<ReportExportAuthorizationGateway> exportAuthorizationProvider) {
        this.dashboardService = dashboardService;
        this.interactiveQueryService = interactiveQueryService;
        this.exportTaskService = exportTaskService;
        this.exportQueryService = exportQueryService;
        this.qualityQueryService = qualityQueryService;
        this.qualityIssueService = qualityIssueService;
        this.currentUserProvider = currentUserProvider;
        this.exportAuthorizationProvider = exportAuthorizationProvider;
    }

    @GetMapping("/dashboard/hr")
    @PreAuthorize("hasAuthority('report:hr:view')")
    public Result<?> hrDashboard(@RequestParam String month) {
        ReportCurrentUserGateway user = current();
        List<Long> employeeScope = user.resolveEmployeeScope("report:hr:view", List.of());
        List<Long> departmentScope = user.resolveDepartmentScope("report:hr:view", List.of());
        return Result.success(dashboardService.hr(month, employeeScope, departmentScope, user.currentUserId()));
    }

    @GetMapping("/dashboard/department")
    @PreAuthorize("hasAuthority('report:dept:view')")
    public Result<?> departmentDashboard(@RequestParam String month,
                                         @RequestParam(required = false) List<Long> departmentIds) {
        ReportCurrentUserGateway user = current();
        List<Long> departmentScope = user.resolveDepartmentScope("report:dept:view", safe(departmentIds));
        List<Long> employeeScope = user.resolveEmployeeScope("report:dept:view", List.of());
        return Result.success(dashboardService.department(
                month, employeeScope, departmentScope, user.currentUserId()));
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
        ReportCurrentUserGateway user = current();
        List<Long> departmentScope = user.resolveDepartmentScope("report:decision:view", safe(departmentIds));
        List<Long> employeeScope = user.resolveEmployeeScope("report:decision:view", List.of());
        return Result.success(dashboardService.decision(
                month, employeeScope, departmentScope, user.currentUserId()));
    }

    @GetMapping("/attendance/monthly")
    @PreAuthorize("hasAnyAuthority('report:hr:view','report:attendance:export')")
    public Result<?> attendance(@RequestParam String month,
                                @RequestParam(required = false) List<Long> employeeIds,
                                @RequestParam(defaultValue = "1") long page,
                                @RequestParam(defaultValue = "20") long size) {
        String permission = grantedPermission("report:hr:view", "report:attendance:export");
        Map<String, Object> params = params(month, current().resolveEmployeeScope(
                permission, safe(employeeIds)), null);
        return Result.success(interactiveQueryService.query("ATTENDANCE_MONTHLY", params,
                current().currentUserId(), page, size));
    }

    @GetMapping("/salary/cost")
    @PreAuthorize("hasAnyAuthority('report:decision:view','report:salary:export')")
    public Result<?> salaryCost(@RequestParam String month, @RequestParam String caliber,
                                @RequestParam(required = false) List<Long> employeeIds,
                                @RequestParam(defaultValue = "1") long page,
                                @RequestParam(defaultValue = "20") long size) {
        String permission = grantedPermission("report:decision:view", "report:salary:export");
        Map<String, Object> params = params(month, current().resolveEmployeeScope(
                permission, safe(employeeIds)), caliber);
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
        ReportCurrentUserGateway user = current();
        List<String> requestedDomains = domain == null || domain.isBlank()
                ? List.of() : List.of(domain.toUpperCase());
        List<String> domains = user.resolveDataQualityDomains(requestedDomains);
        if (!domains.containsAll(requestedDomains)) throw forbidden();
        List<Long> departmentScope = user.resolveDepartmentScope(
                "report:data-quality:view", safe(departmentIds));
        List<Long> employeeScope = user.resolveEmployeeScope("report:data-quality:view", List.of());
        return Result.success(qualityQueryService.page(
                month, domains, status, employeeScope, departmentScope, page, size));
    }

    @PostMapping("/data-quality/issues/{id}/ignore")
    @PreAuthorize("hasAuthority('report:data-quality:view')")
    public Result<?> ignoreIssue(@PathVariable Long id, @Valid @RequestBody IgnoreIssueRequest request) {
        if (!current().canManageQualityIssue(id)) throw forbidden();
        qualityIssueService.ignore(id, request.reason(), current().currentUserId(), LocalDateTime.now());
        return Result.success(null);
    }

    @PostMapping("/exports")
    @PreAuthorize("hasAnyAuthority('report:attendance:export','report:salary:export','report:hr:view','report:decision:view')")
    public Result<?> createExport(@Valid @RequestBody CreateReportExportRequest input) {
        String permission = exportPermission(input.reportType());
        Map<String, Object> query = new LinkedHashMap<>(input.queryParams() == null ? Map.of() : input.queryParams());
        ReportCurrentUserGateway user = current();
        List<Long> requested = numbers(query.get("employeeIds"), "员工");
        List<Long> requestedDepartments = numbers(query.get("departmentIds"), "部门");
        LocalDateTime effectiveTime = reportEffectiveTime(query);
        ReportExportAuthorizationGateway authorization = exportAuthorizationProvider.getIfAvailable();
        if (authorization == null) throw new BusinessException(2_12_002, "报表导出权限复核契约尚未装配");
        query.put("employeeIds", authorization.resolveEmployeeScope(user.currentUserId(), permission,
                requested, effectiveTime, input.requestId() + ":CREATE_EMPLOYEE_SCOPE"));
        query.put("departmentIds", authorization.resolveDepartmentScope(user.currentUserId(), permission,
                requestedDepartments, effectiveTime, input.requestId() + ":CREATE_DEPARTMENT_SCOPE"));
        var task = exportTaskService.create(new CreateReportExportCommand(input.reportType(),
                user.currentUserId(), input.requestId(), query));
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

    private List<Long> numbers(Object value, String fieldName) {
        if (value == null) return List.of();
        if (!(value instanceof List<?> values)) {
            throw new BusinessException(2_12_002, fieldName + "范围格式不合法");
        }
        List<Long> result = new ArrayList<>();
        for (Object item : values) {
            if (!(item instanceof Number number) || number.longValue() <= 0) {
                throw new BusinessException(2_12_002, fieldName + "范围格式不合法");
            }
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

    private LocalDateTime reportEffectiveTime(Map<String, Object> query) {
        Object value = query.containsKey("summaryMonth") ? query.get("summaryMonth")
                : query.get("salaryMonth");
        if (value == null) value = query.get("month");
        try {
            return YearMonth.parse(String.valueOf(value)).atEndOfMonth().atTime(23, 59, 59);
        } catch (RuntimeException exception) {
            throw new BusinessException(2_12_002, "报表导出统计月份不合法");
        }
    }

    private String grantedPermission(String... candidates) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            for (String candidate : candidates) {
                boolean granted = authentication.getAuthorities().stream()
                        .anyMatch(authority -> candidate.equals(authority.getAuthority()));
                if (granted) return candidate;
            }
        }
        throw forbidden();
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

    public record IgnoreIssueRequest(@NotBlank @Size(max = 500) String reason) { }
    public record CreateReportExportRequest(@NotBlank String reportType,
                                            @NotBlank @Size(max = 64) String requestId,
                                            @NotEmpty Map<String, Object> queryParams) { }
}
