package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummaryQuery;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryQueryService;
import com.flowora.hr.modules.report.dto.DataQualityResult;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionGateway;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionSource;
import com.flowora.hr.modules.report.integration.ReportOrganizationGateway;
import com.flowora.hr.modules.report.service.impl.AttendanceMonthlyExportDataProvider;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceMonthlyExportDataProviderTests {
    @Test
    void excludesEmployeesWhoHadNotJoinedByTheReportMonthEnd() {
        AttendanceMonthlySummaryQueryService attendance = mock(AttendanceMonthlySummaryQueryService.class);
        when(attendance.queryConfirmed(any())).thenReturn(List.of(summary(1L)));
        ReportEmployeeDimensionGateway employees = mock(ReportEmployeeDimensionGateway.class);
        when(employees.query(any())).thenReturn(List.of(
                employee(1L, LocalDate.of(2025, 1, 1)),
                employee(2L, LocalDate.of(2026, 7, 19))));
        ReportOrganizationGateway organizations = mock(ReportOrganizationGateway.class);
        when(organizations.departmentNames(any(), any(), any())).thenReturn(Map.of(10L, "测试部门"));
        ReportDataQualityValidator validator = mock(ReportDataQualityValidator.class);
        when(validator.validateAttendanceSources(any(), any())).thenReturn(new DataQualityResult(List.of()));

        var provider = provider(attendance, employees, organizations, validator);
        ReportExportTask task = new ReportExportTask();
        task.setRequesterId(7L);
        task.setReportType("ATTENDANCE_MONTHLY");

        var payload = provider.load(task, Map.of(
                "month", "2026-06", "employeeIds", List.of(1L, 2L), "departmentIds", List.of(10L)));

        assertTrue(payload.qualityViolations().isEmpty());
        assertEquals(1, payload.rows().size());
        assertEquals(1L, payload.rows().getFirst().getFirst());
        ArgumentCaptor<ConfirmedMonthlySummaryQuery> query =
                ArgumentCaptor.forClass(ConfirmedMonthlySummaryQuery.class);
        verify(attendance).queryConfirmed(query.capture());
        assertEquals(List.of(1L), query.getValue().getEmployeeIds());
    }

    @SuppressWarnings("unchecked")
    private AttendanceMonthlyExportDataProvider provider(
            AttendanceMonthlySummaryQueryService attendance,
            ReportEmployeeDimensionGateway employees,
            ReportOrganizationGateway organizations,
            ReportDataQualityValidator validator) {
        ObjectProvider<ReportEmployeeDimensionGateway> employeeProvider = mock(ObjectProvider.class);
        ObjectProvider<ReportOrganizationGateway> organizationProvider = mock(ObjectProvider.class);
        when(employeeProvider.getIfAvailable()).thenReturn(employees);
        when(organizationProvider.getIfAvailable()).thenReturn(organizations);
        return new AttendanceMonthlyExportDataProvider(attendance, employeeProvider, organizationProvider,
                validator, new ReportQueryParameterParser());
    }

    private ReportEmployeeDimensionSource employee(Long id, LocalDate entryDate) {
        return new ReportEmployeeDimensionSource(id, "E" + id, "员工" + id, 10L,
                "REGULAR", entryDate, 1L);
    }

    private ConfirmedMonthlySummary summary(Long employeeId) {
        return ConfirmedMonthlySummary.builder().sourceId(employeeId).employeeId(employeeId)
                .summaryMonth("2026-06").status("CONFIRMED")
                .workDays(new BigDecimal("20.00")).actualWorkDays(new BigDecimal("20.00"))
                .lateCount(0).lateMinutes(0).earlyLeaveCount(0).earlyLeaveMinutes(0)
                .absenceDays(BigDecimal.ZERO).leaveDays(BigDecimal.ZERO).overtimeHours(BigDecimal.ZERO)
                .build();
    }
}
