package com.flowora.hr.modules.salary.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.employee.service.SalaryEmployeeCandidateQueryService;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/salary/candidates")
public class SalaryCandidateController {
    private final SalaryEmployeeCandidateQueryService salaryEmployeeCandidates;
    private final OrganizationQueryService organizations;

    public SalaryCandidateController(SalaryEmployeeCandidateQueryService salaryEmployeeCandidates,
                                     OrganizationQueryService organizations) {
        this.salaryEmployeeCandidates = salaryEmployeeCandidates;
        this.organizations = organizations;
    }

    @GetMapping("/employees")
    @PreAuthorize("hasAnyAuthority('salary:account:manage','salary:batch:create')")
    public Result<?> employees(@RequestParam(required = false) String keyword,
                               @RequestParam(required = false) List<Long> departmentIds,
                               @RequestParam(defaultValue = "1") long page,
                               @RequestParam(defaultValue = "20") long pageSize) {
        return Result.success(salaryEmployeeCandidates.salaryCandidates(keyword,
                departmentIds == null ? List.of() : departmentIds, page, pageSize));
    }

    @GetMapping("/departments")
    @PreAuthorize("hasAnyAuthority('salary:account:manage','salary:batch:create')")
    public Result<?> departments(@RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) List<Long> departmentIds,
                                 @RequestParam(defaultValue = "1") long page,
                                 @RequestParam(defaultValue = "20") long pageSize) {
        return Result.success(organizations.attendanceDepartmentCandidates(keyword,
                departmentIds == null ? List.of() : departmentIds, page, pageSize));
    }
}
