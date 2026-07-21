package com.flowora.hr.modules.report.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.report.dto.DataQualityViolation;
import com.flowora.hr.modules.report.dto.ReportExportPayload;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.integration.ReportFileGateway;
import com.flowora.hr.modules.report.integration.ReportNotificationGateway;
import com.flowora.hr.modules.report.integration.ReportExportAuthorizationGateway;
import com.flowora.hr.modules.report.mapper.ReportExportTaskMapper;
import com.flowora.hr.modules.report.service.impl.ReportExportExecutor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportExportExecutorTests {
    @Test
    void marksStaleRunningTasksFailedSoTheyCanBeRetried() {
        ReportExportTaskMapper mapper = mock(ReportExportTaskMapper.class);
        ReportExportExecutor executor = executor(mapper, mock(ReportExportTaskService.class),
                mock(ReportFileGateway.class), new ReportExportPayload("a.xlsx", "a",
                        List.of("A"), List.of(List.of("safe")), List.of()), List.of(9L));
        LocalDateTime now = LocalDateTime.of(2026, 7, 15, 12, 0);

        executor.recoverTimedOutRunning(now);

        verify(mapper).failTimedOutRunning(eq(now.minusMinutes(30)), eq(now));
    }

    @Test
    void blocksWholeExportWhenProviderReturnsCriticalQualityViolation() {
        ReportExportTaskService taskService = mock(ReportExportTaskService.class);
        ReportFileGateway fileGateway = mock(ReportFileGateway.class);
        ReportExportExecutor executor = executor(taskService, fileGateway, new ReportExportPayload("a.xlsx", "a",
                List.of("A"), List.of(List.of("unsafe")), List.of(new DataQualityViolation(
                "ATTENDANCE", "ATT_MONTHLY_SUMMARY", 1L, 2L, "NEGATIVE_VALUE", "ERROR", "异常"))));

        executor.executeClaimed(task());

        verify(taskService).fail(eq(1L), eq(ReportExportPolicy.DATA_QUALITY_BLOCKED), any(), any());
        verify(fileGateway, never()).uploadAndBind(any(), any(), any(), any(), anyLong(), anyLong(), any());
    }

    @Test
    void writesUploadsAndCompletesValidExport() {
        ReportExportTaskService taskService = mock(ReportExportTaskService.class);
        ReportFileGateway fileGateway = mock(ReportFileGateway.class);
        when(fileGateway.uploadAndBind(any(), any(), any(), any(), anyLong(), anyLong(), any())).thenReturn(20L);
        ReportExportExecutor executor = executor(taskService, fileGateway, new ReportExportPayload("a.xlsx", "a",
                List.of("A"), List.of(List.of("safe")), List.of()));

        executor.executeClaimed(task());

        verify(fileGateway).uploadAndBind(eq("a.xlsx"), any(), any(), eq("REPORT_EXPORT"),
                eq(1L), eq(7L), any());
        verify(taskService).complete(eq(1L), eq(20L), any());
        verify(taskService, never()).fail(anyLong(), any(), any(), any());
    }

    @Test
    void failsWhenRequesterNoLongerHasTheFrozenEmployeeScope() {
        ReportExportTaskService taskService = mock(ReportExportTaskService.class);
        ReportFileGateway fileGateway = mock(ReportFileGateway.class);
        ReportExportExecutor executor = executor(taskService, fileGateway, new ReportExportPayload("a.xlsx", "a",
                List.of("A"), List.of(List.of("safe")), List.of()), List.of());

        executor.executeClaimed(task());

        verify(taskService).fail(eq(1L), eq(ReportExportPolicy.AUTHORIZATION_EXPIRED), any(), any());
        verify(fileGateway, never()).uploadAndBind(any(), any(), any(), any(), anyLong(), anyLong(), any());
    }

    @Test
    void revalidatesFrozenScopeAtTheReportMonthEnd() {
        ReportExportDataProvider provider = mock(ReportExportDataProvider.class);
        when(provider.supports("ATTENDANCE_MONTHLY")).thenReturn(true);
        when(provider.load(any(), any())).thenReturn(new ReportExportPayload(
                "a.xlsx", "a", List.of("A"), List.of(List.of("safe")), List.of()));
        @SuppressWarnings("unchecked") ObjectProvider<ReportFileGateway> fileProvider = mock(ObjectProvider.class);
        ReportFileGateway fileGateway = mock(ReportFileGateway.class);
        when(fileProvider.getIfAvailable()).thenReturn(fileGateway);
        when(fileGateway.uploadAndBind(any(), any(), any(), any(), anyLong(), anyLong(), any())).thenReturn(20L);
        @SuppressWarnings("unchecked") ObjectProvider<ReportNotificationGateway> notificationProvider =
                mock(ObjectProvider.class);
        @SuppressWarnings("unchecked") ObjectProvider<ReportExportAuthorizationGateway> authorizationProvider =
                mock(ObjectProvider.class);
        ReportExportAuthorizationGateway authorization = mock(ReportExportAuthorizationGateway.class);
        when(authorizationProvider.getIfAvailable()).thenReturn(authorization);
        LocalDateTime monthEnd = LocalDateTime.of(2026, 7, 31, 23, 59, 59);
        when(authorization.resolveEmployeeScope(anyLong(), any(), any(), eq(monthEnd), any()))
                .thenReturn(List.of(9L));
        when(authorization.resolveDepartmentScope(anyLong(), any(), any(), eq(monthEnd), any()))
                .thenReturn(List.of(3L));
        ReportExportExecutor executor = new ReportExportExecutor(mock(ReportExportTaskMapper.class),
                mock(ReportExportTaskService.class), List.of(provider), fileProvider, notificationProvider,
                authorizationProvider, mock(ReportDataQualityIssueService.class),
                new XlsxReportWriter(), new ObjectMapper());

        executor.executeClaimed(task());

        verify(authorization).resolveEmployeeScope(eq(7L), eq("report:attendance:export"),
                eq(List.of(9L)), eq(monthEnd), any());
        verify(authorization).resolveDepartmentScope(eq(7L), eq("report:attendance:export"),
                eq(List.of(3L)), eq(monthEnd), any());
    }

    private ReportExportExecutor executor(ReportExportTaskService taskService, ReportFileGateway fileGateway,
                                          ReportExportPayload payload) {
        return executor(taskService, fileGateway, payload, List.of(9L));
    }

    private ReportExportExecutor executor(ReportExportTaskService taskService, ReportFileGateway fileGateway,
                                           ReportExportPayload payload, List<Long> authorizedScope) {
        return executor(mock(ReportExportTaskMapper.class), taskService, fileGateway, payload, authorizedScope);
    }

    private ReportExportExecutor executor(ReportExportTaskMapper mapper, ReportExportTaskService taskService,
                                           ReportFileGateway fileGateway, ReportExportPayload payload,
                                           List<Long> authorizedScope) {
        ReportExportDataProvider provider = mock(ReportExportDataProvider.class);
        when(provider.supports("ATTENDANCE_MONTHLY")).thenReturn(true);
        when(provider.load(any(), any())).thenReturn(payload);
        @SuppressWarnings("unchecked") ObjectProvider<ReportFileGateway> fileProvider = mock(ObjectProvider.class);
        when(fileProvider.getIfAvailable()).thenReturn(fileGateway);
        @SuppressWarnings("unchecked") ObjectProvider<ReportNotificationGateway> notificationProvider = mock(ObjectProvider.class);
        @SuppressWarnings("unchecked") ObjectProvider<ReportExportAuthorizationGateway> authorizationProvider =
                mock(ObjectProvider.class);
        ReportExportAuthorizationGateway authorizationGateway = mock(ReportExportAuthorizationGateway.class);
        when(authorizationProvider.getIfAvailable()).thenReturn(authorizationGateway);
        when(authorizationGateway.resolveEmployeeScope(anyLong(), any(), any(), any(), any()))
                .thenReturn(authorizedScope);
        when(authorizationGateway.resolveDepartmentScope(anyLong(), any(), any(), any(), any()))
                .thenReturn(List.of(3L));
        return new ReportExportExecutor(mapper, taskService, List.of(provider),
                fileProvider, notificationProvider, authorizationProvider,
                mock(ReportDataQualityIssueService.class),
                new XlsxReportWriter(), new ObjectMapper());
    }

    private ReportExportTask task() {
        ReportExportTask task = new ReportExportTask();
        task.setId(1L); task.setRequesterId(7L); task.setRequestId("req-1");
        task.setReportType("ATTENDANCE_MONTHLY"); task.setStatus("RUNNING");
        task.setQueryParams("{\"month\":\"2026-07\",\"employeeIds\":[9],\"departmentIds\":[3]}");
        return task;
    }
}
