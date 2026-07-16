package com.flowora.hr.modules.employee.integration;

import com.flowora.hr.modules.employee.dto.BankPaymentEmployeeBatchQuery;
import com.flowora.hr.modules.employee.dto.EmployeeSummaryBatchQuery;
import com.flowora.hr.modules.employee.service.EmployeeBankPaymentQueryService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.report.integration.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.YearMonth;
import java.util.List;

@Component @RequiredArgsConstructor
class ReportEmployeeDimensionGatewayAdapter implements ReportEmployeeDimensionGateway {
    private final EmployeeQueryService employees;
    @Override public List<ReportEmployeeDimensionSource> query(ReportEmployeeDimensionQuery query) {
        if (query.requesterId() == null) throw new IllegalStateException("Report caller is required");
        return employees.batchSummary(new EmployeeSummaryBatchQuery(query.employeeIds(), query.fields(), query.effectiveTime())).records().stream()
                .map(e -> new ReportEmployeeDimensionSource(e.employeeId(), e.employeeNo(), e.name(), e.departmentId(), e.employmentStatus(), e.entryDate(), e.version())).toList();
    }
}
@Component @RequiredArgsConstructor
class ReportEmployeeBankPaymentGatewayAdapter implements ReportEmployeeBankPaymentGateway {
    private final EmployeeBankPaymentQueryService employees;
    @Override public ReportEmployeeBankPaymentResult query(ReportEmployeeBankPaymentQuery query) {
        if (query.requesterId() == null) throw new IllegalStateException("Report caller is required");
        var result = employees.query(new BankPaymentEmployeeBatchQuery(query.employeeIds(), YearMonth.parse(query.salaryMonth()), query.paymentDate(), query.requestId()));
        return new ReportEmployeeBankPaymentResult(result.records().stream().map(e -> new ReportEmployeeBankPaymentSource(e.getEmployeeId(),e.getEmployeeNo(),e.getName(),e.getBankAccount(),e.getBankName())).toList(),
                result.missingEmployees().stream().map(e -> new ReportEmployeeBankPaymentMissing(e.employeeId(),e.reason().name())).toList());
    }
}
