package com.flowora.hr.modules.employee.integration;

import com.flowora.hr.modules.employee.dto.EmployeeSummaryBatchQuery;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.EmployeeSummaryBatchResult;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionQuery;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportEmployeeDimensionGatewayAdapterTest {
    @Test
    void mapsCompleteEmployeeSummaryFieldsForReportConsumers() {
        EmployeeQueryService employees = mock(EmployeeQueryService.class);
        ReportEmployeeDimensionGatewayAdapter adapter = new ReportEmployeeDimensionGatewayAdapter(employees);
        LocalDateTime effectiveTime = LocalDateTime.of(2026, 7, 31, 23, 59, 59);
        EmployeeSummary summary = new EmployeeSummary(1001L, "E001", "Zhang San", 10L, 100L,
                "Engineer", "P5", "REGULAR", LocalDate.of(2024, 1, 8), 7L);
        when(employees.batchSummary(any(EmployeeSummaryBatchQuery.class))).thenReturn(
                new EmployeeSummaryBatchResult(List.of(summary), List.of(), "employee-2026-07"));

        var result = adapter.query(new ReportEmployeeDimensionQuery(List.of(1001L),
                Set.of("employeeNo", "name", "departmentId", "employmentStatus", "entryDate", "version"),
                effectiveTime, 9L));

        assertEquals(1, result.size());
        assertEquals("E001", result.getFirst().employeeNo());
        assertEquals("Zhang San", result.getFirst().name());
        assertEquals(10L, result.getFirst().departmentId());
        assertEquals("REGULAR", result.getFirst().employmentStatus());
        assertEquals(LocalDate.of(2024, 1, 8), result.getFirst().entryDate());
        assertEquals(7L, result.getFirst().version());
        verify(employees).batchSummary(new EmployeeSummaryBatchQuery(List.of(1001L),
                Set.of("employeeNo", "name", "departmentId", "employmentStatus", "entryDate", "version"), effectiveTime));
    }
}
