package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class SalaryAccountScopeValidator {
    private static final int PAGE_SIZE = 200;
    private final EmployeeQueryService employees;
    private final OrganizationQueryService organizations;

    public SalaryAccountScopeValidator(EmployeeQueryService employees, OrganizationQueryService organizations) {
        this.employees = employees;
        this.organizations = organizations;
    }

    public void validate(String scopeType, List<Long> scopeValues) {
        if ("DEPT".equals(scopeType)) validateDepartments(scopeValues);
        else if ("EMPLOYEE".equals(scopeType)) validateEmployees(scopeValues);
    }

    private void validateDepartments(List<Long> requested) {
        Set<Long> actual = new HashSet<>();
        for (int from = 0; from < requested.size(); from += PAGE_SIZE) {
            List<Long> chunk = requested.subList(from, Math.min(requested.size(), from + PAGE_SIZE));
            organizations.attendanceDepartmentCandidates(null, chunk, 1, PAGE_SIZE).getRecords()
                    .forEach(item -> actual.add(item.departmentId()));
        }
        if (!actual.equals(new HashSet<>(requested))) throw invalid("账套包含不存在、停用或越权部门");
    }

    private void validateEmployees(List<Long> requested) {
        Set<Long> actual = new HashSet<>();
        for (int page = 1; page <= 100; page++) {
            var result = employees.attendanceCandidates(null, List.of(), page, PAGE_SIZE);
            result.getRecords().forEach(item -> actual.add(item.employeeId()));
            if ((long) page * PAGE_SIZE >= result.getTotal()) break;
        }
        if (!actual.containsAll(requested)) throw invalid("账套包含不存在、离职或越权员工");
    }

    private BusinessException invalid(String message) {
        return new BusinessException(2_08_001, message);
    }
}
