package com.flowora.hr.modules.report.controller;

import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.integration.ReportCurrentUserGateway;
import com.flowora.hr.modules.report.integration.ReportExportAuthorizationGateway;
import com.flowora.hr.modules.report.service.ReportDashboardService;
import com.flowora.hr.modules.report.service.ReportDataQualityIssueService;
import com.flowora.hr.modules.report.service.ReportDataQualityQueryService;
import com.flowora.hr.modules.report.service.ReportExportQueryService;
import com.flowora.hr.modules.report.service.ReportExportTaskService;
import com.flowora.hr.modules.report.service.ReportInteractiveQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportControllerExportTests {

    @Test
    void freezesExportScopeAtTheRequestedReportMonthEnd() {
        ReportCurrentUserGateway current = mock(ReportCurrentUserGateway.class);
        when(current.currentUserId()).thenReturn(7L);
        @SuppressWarnings("unchecked") ObjectProvider<ReportCurrentUserGateway> currentProvider =
                mock(ObjectProvider.class);
        when(currentProvider.getIfAvailable()).thenReturn(current);
        ReportExportAuthorizationGateway authorization = mock(ReportExportAuthorizationGateway.class);
        LocalDateTime monthEnd = LocalDateTime.of(2026, 6, 30, 23, 59, 59);
        when(authorization.resolveEmployeeScope(eq(7L), eq("report:salary:export"),
                eq(List.of()), eq(monthEnd), any())).thenReturn(List.of(9L));
        when(authorization.resolveDepartmentScope(eq(7L), eq("report:salary:export"),
                eq(List.of()), eq(monthEnd), any())).thenReturn(List.of());
        @SuppressWarnings("unchecked") ObjectProvider<ReportExportAuthorizationGateway> authorizationProvider =
                mock(ObjectProvider.class);
        when(authorizationProvider.getIfAvailable()).thenReturn(authorization);
        ReportExportTaskService tasks = mock(ReportExportTaskService.class);
        ReportExportTask task = new ReportExportTask();
        task.setId(1L);
        when(tasks.create(any())).thenReturn(task);
        ReportController controller = new ReportController(mock(ReportDashboardService.class),
                mock(ReportInteractiveQueryService.class), tasks, mock(ReportExportQueryService.class),
                mock(ReportDataQualityQueryService.class), mock(ReportDataQualityIssueService.class),
                currentProvider, authorizationProvider);

        controller.createExport(new ReportController.CreateReportExportRequest(
                "SALARY_DETAIL", "request-1", Map.of("month", "2026-06",
                "employeeIds", List.of(), "departmentIds", List.of(), "caliber", "ACTUAL")));

        verify(authorization).resolveEmployeeScope(eq(7L), eq("report:salary:export"),
                eq(List.of()), eq(monthEnd), any());
        verify(authorization).resolveDepartmentScope(eq(7L), eq("report:salary:export"),
                eq(List.of()), eq(monthEnd), any());
    }
}
