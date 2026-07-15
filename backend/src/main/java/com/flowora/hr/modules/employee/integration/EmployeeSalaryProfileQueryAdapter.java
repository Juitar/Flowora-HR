package com.flowora.hr.modules.employee.integration;

import com.flowora.hr.modules.employee.dto.SalaryProfileBatchQuery;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.salary.integration.EmployeeSalaryProfileQuery;
import com.flowora.hr.modules.salary.integration.EmployeeSalaryProfileQueryService;
import com.flowora.hr.modules.salary.integration.EmployeeSalaryProfileSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.List;

@Component @RequiredArgsConstructor
public class EmployeeSalaryProfileQueryAdapter implements EmployeeSalaryProfileQueryService {
    private final EmployeeQueryService employees;
    @Override public List<EmployeeSalaryProfileSource> query(EmployeeSalaryProfileQuery query) {
        return employees.batchSalaryProfiles(new SalaryProfileBatchQuery(query.employeeIds(), query.salaryMonth() == null ? java.time.YearMonth.now() : java.time.YearMonth.parse(query.salaryMonth()), query.effectiveDate(), query.requestId())).stream()
                .map(v -> new EmployeeSalaryProfileSource(v.employeeId(),v.found(),v.reason(),v.salaryAccountId(),v.baseSalary(),v.positionAllowance(),v.performanceBase(),v.probationRatio(),v.socialSecurityBase(),v.socialSecurityRate(),v.housingFundBase(),v.housingFundRate(),v.effectiveStartDate(),v.effectiveEndDate())).toList();
    }
}
