package com.flowora.hr.common.exception;

import com.flowora.hr.modules.attendance.controller.AttendanceController;
import com.flowora.hr.modules.attendance.integration.AttendanceCurrentUserGateway;
import com.flowora.hr.modules.attendance.service.AttendanceApplicationService;
import com.flowora.hr.modules.attendance.service.AttendanceCheckinService;
import com.flowora.hr.modules.attendance.service.AttendanceDailySummaryService;
import com.flowora.hr.modules.attendance.service.AttendanceGroupService;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlyReviewService;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryService;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.attendance.service.EmployeeShiftCalendarService;
import com.flowora.hr.modules.attendance.service.WorkCalendarService;
import com.flowora.hr.modules.report.controller.ReportController;
import com.flowora.hr.modules.report.integration.ReportCurrentUserGateway;
import com.flowora.hr.modules.report.service.ReportDashboardService;
import com.flowora.hr.modules.report.service.ReportDataQualityIssueService;
import com.flowora.hr.modules.report.service.ReportDataQualityQueryService;
import com.flowora.hr.modules.report.service.ReportExportQueryService;
import com.flowora.hr.modules.report.service.ReportExportTaskService;
import com.flowora.hr.modules.report.service.ReportInteractiveQueryService;
import com.flowora.hr.modules.salary.controller.SalaryController;
import com.flowora.hr.modules.salary.integration.SalaryCurrentUserGateway;
import com.flowora.hr.modules.salary.service.SalaryAdjustmentService;
import com.flowora.hr.modules.salary.service.SalaryBatchApprovalService;
import com.flowora.hr.modules.salary.service.SalaryBatchLifecycleService;
import com.flowora.hr.modules.salary.service.SalaryBatchService;
import com.flowora.hr.modules.salary.service.SalaryCalculationService;
import com.flowora.hr.modules.salary.service.SalaryConfigurationService;
import com.flowora.hr.modules.salary.service.SalaryPayslipService;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlternativePermissionScopeTests {
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void reportUsesSalaryExportPermissionWhenDecisionPermissionIsAbsent() {
        authenticate("report:salary:export");
        ReportCurrentUserGateway gateway = mock(ReportCurrentUserGateway.class);
        when(gateway.resolveEmployeeScope(eq("report:salary:export"), any())).thenReturn(List.of(7L));
        when(gateway.currentUserId()).thenReturn(9L);
        @SuppressWarnings("unchecked") ObjectProvider<ReportCurrentUserGateway> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(gateway);
        ReportController controller = new ReportController(mock(ReportDashboardService.class),
                mock(ReportInteractiveQueryService.class), mock(ReportExportTaskService.class),
                mock(ReportExportQueryService.class), mock(ReportDataQualityQueryService.class),
                mock(ReportDataQualityIssueService.class), provider, mock(ObjectProvider.class));

        controller.salaryCost("2026-07", "ACTUAL", List.of(7L), 1, 20);

        verify(gateway).resolveEmployeeScope("report:salary:export", List.of(7L));
    }

    @Test
    void attendanceUsesGroupManagePermissionWhenRecordViewIsAbsent() {
        authenticate("att:group:manage");
        AttendanceCurrentUserGateway gateway = mock(AttendanceCurrentUserGateway.class);
        when(gateway.resolveEmployeeScope(eq("att:group:manage"), any())).thenReturn(List.of(7L));
        @SuppressWarnings("unchecked") ObjectProvider<AttendanceCurrentUserGateway> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(gateway);
        AttendanceController controller = new AttendanceController(mock(AttendanceGroupService.class),
                mock(WorkCalendarService.class), mock(EmployeeShiftCalendarService.class),
                mock(AttendanceCheckinService.class), mock(AttendanceApplicationService.class),
                mock(AttendanceQueryService.class), mock(AttendanceDailySummaryService.class),
                mock(AttendanceMonthlySummaryService.class), mock(AttendanceMonthlyReviewService.class), provider);

        controller.shifts("2026-07", List.of(7L), 1, 20);

        verify(gateway).resolveEmployeeScope("att:group:manage", List.of(7L));
    }

    @Test
    void salaryUsesAuditPermissionWhenCalculatePermissionIsAbsent() {
        authenticate("salary:batch:audit");
        SalaryCurrentUserGateway gateway = mock(SalaryCurrentUserGateway.class);
        when(gateway.resolveEmployeeScope(eq("salary:batch:audit"), any())).thenReturn(List.of(7L));
        @SuppressWarnings("unchecked") ObjectProvider<SalaryCurrentUserGateway> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(gateway);
        SalaryController controller = new SalaryController(mock(SalaryConfigurationService.class),
                mock(SalaryBatchService.class), mock(SalaryCalculationService.class),
                mock(SalaryAdjustmentService.class), mock(SalaryBatchApprovalService.class),
                mock(SalaryBatchLifecycleService.class), mock(SalaryPayslipService.class),
                mock(SalaryQueryService.class), provider);

        controller.batches(1, 20, "2026-07", null, List.of(7L));

        verify(gateway).resolveEmployeeScope("salary:batch:audit", List.of(7L));
    }

    private void authenticate(String authority) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "tester", "n/a", List.of(new SimpleGrantedAuthority(authority))));
    }
}
