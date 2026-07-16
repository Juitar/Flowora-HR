package com.flowora.hr.modules.attendance.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.dto.EmployeeSummaryBatchQuery;
import com.flowora.hr.modules.attendance.integration.AttendanceCurrentUserGateway;
import com.flowora.hr.modules.attendance.vo.AttendanceEmployeeSummaryView;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/attendance/candidates")
public class AttendanceCandidateController {
    private final EmployeeQueryService employees;
    private final OrganizationQueryService organizations;
    private final ObjectProvider<AttendanceCurrentUserGateway> currentUsers;

    public AttendanceCandidateController(EmployeeQueryService employees,
                                         OrganizationQueryService organizations,
                                         ObjectProvider<AttendanceCurrentUserGateway> currentUsers) {
        this.employees = employees;
        this.organizations = organizations;
        this.currentUsers = currentUsers;
    }

    @GetMapping("/employees")
    @PreAuthorize("hasAnyAuthority('att:group:manage','att:summary:review')")
    public Result<?> employees(@RequestParam(required = false) String keyword,
                               @RequestParam(required = false) List<Long> departmentIds,
                               @RequestParam(defaultValue = "1") long page,
                               @RequestParam(defaultValue = "20") long pageSize) {
        return Result.success(employees.attendanceCandidates(keyword,
                departmentIds == null ? List.of() : departmentIds, page, pageSize));
    }

    @GetMapping("/departments")
    @PreAuthorize("hasAuthority('att:group:manage')")
    public Result<?> departments(@RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) List<Long> departmentIds,
                                 @RequestParam(defaultValue = "1") long page,
                                 @RequestParam(defaultValue = "20") long pageSize) {
        return Result.success(organizations.attendanceDepartmentCandidates(keyword,
                departmentIds == null ? List.of() : departmentIds, page, pageSize));
    }

    @GetMapping("/employee-summaries")
    @PreAuthorize("hasAnyAuthority('att:group:manage','att:record:view','att:summary:review')")
    public Result<?> employeeSummaries(@RequestParam List<Long> employeeIds) {
        if (employeeIds.isEmpty() || employeeIds.size() > 500) {
            throw new com.flowora.hr.common.exception.BusinessException(2_07_002, "员工摘要范围不合法");
        }
        AttendanceCurrentUserGateway current = currentUsers.getIfAvailable();
        if (current == null) throw new com.flowora.hr.common.exception.BusinessException(2_01_001, "当前用户上下文尚未装配");
        String permission = grantedPermission("att:record:view", "att:summary:review", "att:group:manage");
        List<Long> allowed = current.resolveEmployeeScope(permission, employeeIds);
        if (!new java.util.LinkedHashSet<>(allowed).equals(new java.util.LinkedHashSet<>(employeeIds))) {
            throw new com.flowora.hr.common.exception.BusinessException(2_07_001, "无权访问员工摘要");
        }
        var result = employees.batchSummary(new EmployeeSummaryBatchQuery(employeeIds,
                java.util.Set.of("employeeNo", "name", "departmentId", "employmentStatus"), null));
        List<Long> departmentIds = result.records().stream().map(item -> item.departmentId())
                .filter(java.util.Objects::nonNull).distinct().toList();
        java.util.Map<Long, String> departmentNames = departmentIds.isEmpty() ? java.util.Map.of()
                : organizations.attendanceDepartmentCandidates(null, departmentIds, 1, 200).getRecords().stream()
                .collect(java.util.stream.Collectors.toMap(item -> item.departmentId(), item -> item.departmentName()));
        return Result.success(result.records().stream().map(item -> new AttendanceEmployeeSummaryView(
                item.employeeId(), item.employeeNo(), item.name(), item.departmentId(),
                departmentNames.get(item.departmentId()), item.employmentStatus())).toList());
    }

    private String grantedPermission(String... candidates) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            for (String candidate : candidates) {
                if (authentication.getAuthorities().stream().anyMatch(item -> candidate.equals(item.getAuthority()))) return candidate;
            }
        }
        throw new com.flowora.hr.common.exception.BusinessException(2_07_001, "无权访问员工摘要");
    }
}
