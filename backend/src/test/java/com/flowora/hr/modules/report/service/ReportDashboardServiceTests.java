package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryQueryService;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.attendance.vo.LeaveBalanceView;
import com.flowora.hr.modules.report.integration.ReportDepartureStatisticsGateway;
import com.flowora.hr.modules.report.integration.ReportDepartureStatisticsResult;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionGateway;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionSource;
import com.flowora.hr.modules.report.integration.ReportPendingApprovalGateway;
import com.flowora.hr.modules.report.mapper.ReportDataQualityIssueMapper;
import com.flowora.hr.modules.report.mapper.ReportDeptMonthlySummaryMapper;
import com.flowora.hr.modules.report.service.impl.ReportDashboardServiceImpl;
import com.flowora.hr.modules.report.vo.HrDashboardData;
import com.flowora.hr.modules.report.vo.PersonalDashboardData;
import com.flowora.hr.modules.report.vo.ReportQualityResponse;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import com.flowora.hr.modules.salary.dto.SalaryCostSource;
import com.flowora.hr.modules.salary.service.SalaryReportQueryService;
import com.flowora.hr.modules.salary.vo.PayslipListView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

class ReportDashboardServiceTests {
    private final ReportDeptMonthlySummaryMapper departmentMapper = mock(ReportDeptMonthlySummaryMapper.class);
    private final ReportDataQualityIssueMapper issueMapper = mock(ReportDataQualityIssueMapper.class);
    private final AttendanceMonthlySummaryQueryService attendanceService =
            mock(AttendanceMonthlySummaryQueryService.class);
    private final AttendanceQueryService attendanceQueryService = mock(AttendanceQueryService.class);
    private final SalaryQueryService salaryQueryService = mock(SalaryQueryService.class);
    private final SalaryReportQueryService salaryReportQueryService = mock(SalaryReportQueryService.class);
    private final ReportEmployeeDimensionGateway employeeGateway = mock(ReportEmployeeDimensionGateway.class);
    private final ReportDepartureStatisticsGateway departureGateway = mock(ReportDepartureStatisticsGateway.class);
    private final ReportPendingApprovalGateway approvalGateway = mock(ReportPendingApprovalGateway.class);

    @Test
    void aggregatesHrDashboardOnlyFromTheAuthorizedInteractiveScope() {
        when(employeeGateway.query(any())).thenReturn(List.of(
                employee(1L, 10L, "PROBATION", LocalDate.of(2026, 7, 1)),
                employee(2L, 10L, "REGULAR", LocalDate.of(2025, 1, 1))));
        when(attendanceService.queryConfirmed(any())).thenReturn(List.of(
                attendance(1L, "CONFIRMED", 1, 0, "0.00"),
                attendance(2L, "LOCKED", 0, 0, "0.00")));
        when(departureGateway.query(any())).thenReturn(
                new ReportDepartureStatisticsResult(1, LocalDateTime.now()));
        when(approvalGateway.countPending(anyLong(), any())).thenReturn(3);
        when(issueMapper.selectCount(any())).thenReturn(0L);

        ReportQualityResponse<HrDashboardData> result = service(true).hr(
                "2026-07", List.of(1L, 2L), List.of(10L), 9L);

        assertEquals("VALID", result.dataQualityStatus());
        assertEquals(new BigDecimal("2"), result.data().metrics().get("ACTIVE_EMPLOYEE_COUNT"));
        assertEquals(new BigDecimal("1"), result.data().metrics().get("PROBATION_COUNT"));
        assertEquals(new BigDecimal("1"), result.data().metrics().get("NEW_EMPLOYEE_COUNT"));
        assertEquals(new BigDecimal("1"), result.data().metrics().get("LEAVE_EMPLOYEE_COUNT"));
        assertEquals(new BigDecimal("3"), result.data().metrics().get("PENDING_APPROVAL_COUNT"));
        assertEquals(new BigDecimal("1"), result.data().metrics().get("ATTENDANCE_ANOMALY_COUNT"));
    }

    @Test
    void derivesDepartmentScopeFromAuthorizedEmployeesForAllScope() {
        when(employeeGateway.query(any())).thenReturn(List.of(
                employee(1L, 10L, "REGULAR", LocalDate.of(2025, 1, 1)),
                employee(2L, 20L, "REGULAR", LocalDate.of(2025, 1, 1))));
        when(attendanceService.queryConfirmed(any())).thenReturn(List.of(
                attendance(1L, "CONFIRMED", 0, 0, "0.00"),
                attendance(2L, "CONFIRMED", 0, 0, "0.00")));
        when(departureGateway.query(any())).thenReturn(
                new ReportDepartureStatisticsResult(0, LocalDateTime.now()));
        when(approvalGateway.countPending(anyLong(), any())).thenReturn(0);
        when(issueMapper.selectCount(any())).thenReturn(0L);

        var result = service(true).hr("2026-07", List.of(1L, 2L), List.of(), 9L);

        assertEquals("VALID", result.dataQualityStatus());
        assertEquals(new BigDecimal("2"), result.data().metrics().get("ACTIVE_EMPLOYEE_COUNT"));
    }

    @Test
    void excludesEmployeesWhoseEntryDateIsAfterTheReportMonthEnd() {
        when(employeeGateway.query(any())).thenReturn(List.of(
                employee(1L, 10L, "REGULAR", LocalDate.of(2025, 1, 1)),
                employee(2L, 10L, "REGULAR", LocalDate.of(2026, 7, 19))));
        when(attendanceService.queryConfirmed(any())).thenReturn(List.of(
                attendanceForMonth(1L, "2026-06")));
        when(departureGateway.query(any())).thenReturn(
                new ReportDepartureStatisticsResult(0, LocalDateTime.now()));
        when(approvalGateway.countPending(anyLong(), any())).thenReturn(0);
        when(issueMapper.selectCount(any())).thenReturn(0L);

        var result = service(true).hr("2026-06", List.of(1L, 2L), List.of(10L), 9L);

        assertEquals("VALID", result.dataQualityStatus());
        assertEquals(new BigDecimal("1"), result.data().metrics().get("ACTIVE_EMPLOYEE_COUNT"));
    }

    @Test
    void returnsUnavailableInsteadOfUsingAnUnscopedGlobalSnapshotWhenDependencyIsMissing() {
        when(issueMapper.selectCount(any())).thenReturn(0L);

        ReportQualityResponse<HrDashboardData> result = service(false).hr(
                "2026-07", List.of(1L), List.of(10L), 9L);

        assertEquals("INVALID", result.dataQualityStatus());
        assertNull(result.data());
        assertEquals("HR 概览实时聚合依赖尚未装配", result.qualityMessage());
    }

    @Test
    void rejectsAnInvalidStatisticsMonthAsARequestError() {
        assertThrows(BusinessException.class, () -> service(false).hr(
                "2026-13", List.of(1L), List.of(10L), 9L));
    }

    @Test
    void fallsBackToAuthorizedRealtimeDepartmentAggregationWithActualCost() {
        when(employeeGateway.query(any())).thenReturn(List.of(
                employee(1L, 10L, "REGULAR", LocalDate.of(2025, 1, 1)),
                employee(2L, 10L, "REGULAR", LocalDate.of(2025, 1, 1))));
        when(attendanceService.queryConfirmed(any())).thenReturn(List.of(
                departmentAttendance(1L, 1, "1.00", "20.00", "19.00", "8.00"),
                departmentAttendance(2L, 0, "0.00", "20.00", "20.00", "0.00")));
        when(salaryReportQueryService.queryCostSources(any())).thenReturn(List.of(
                salary(1L, "PAID", "10000.00"), salary(2L, "LOCKED", "12000.00")));
        when(issueMapper.selectCount(any())).thenReturn(0L);

        var result = service(true).department("2026-07", List.of(1L, 2L), List.of(10L), 9L);

        assertEquals("VALID", result.dataQualityStatus());
        assertEquals(new BigDecimal("0.9750"), result.data().getFirst().attendanceRate());
        assertEquals(1, result.data().getFirst().lateCount());
        assertEquals(1, result.data().getFirst().leaveRequestEmployeeCount());
        assertEquals(new BigDecimal("22000.00"), result.data().getFirst().salaryCost());
        assertEquals(new BigDecimal("11000.00"), result.data().getFirst().averageSalary());
        assertEquals("ACTUAL", result.data().getFirst().costCaliber());
    }

    @Test
    void decisionDashboardIncludesConfirmedAbnormalBatchCaliber() {
        when(employeeGateway.query(any())).thenReturn(List.of(
                employee(1L, 10L, "REGULAR", LocalDate.of(2025, 1, 1))));
        when(attendanceService.queryConfirmed(any())).thenReturn(List.of(
                departmentAttendance(1L, 0, "0.00", "20.00", "20.00", "0.00")));
        when(salaryReportQueryService.queryCostSources(any())).thenReturn(List.of(
                salary(1L, "PAID", "10000.00")));
        when(salaryReportQueryService.countAbnormalBatches(any())).thenReturn(2L);
        when(issueMapper.selectCount(any())).thenReturn(0L);

        var result = service(true).decision("2026-07", List.of(1L), List.of(10L), 9L);

        assertEquals("VALID", result.dataQualityStatus());
        assertEquals("ACTUAL", result.data().costCaliber());
        assertEquals(new BigDecimal("10000.00"), result.data().totalLaborCost());
        assertEquals(2L, result.data().abnormalSalaryBatchCount());
        verify(employeeGateway, times(1)).query(any());
    }

    @Test
    void personalDashboardAggregatesOnlyTheRequestedEmployee() {
        when(attendanceService.queryConfirmed(any())).thenReturn(List.of(
                attendance(7L, "CONFIRMED", 1, 0, "0.00")));
        LeaveBalanceView balance = new LeaveBalanceView(
                "ANNUAL", 2026, new BigDecimal("80.00"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("80.00"));
        when(attendanceQueryService.myBalances(7L, 2026)).thenReturn(List.of(balance));
        PayslipListView payslip = new PayslipListView(
                20L, "2026-07", new BigDecimal("8000.00"), "PUBLISHED", null);
        when(salaryQueryService.myPayslips(7L)).thenReturn(List.of(payslip));

        ReportQualityResponse<PersonalDashboardData> result = service(false).personal("2026-07", 7L);

        assertEquals("VALID", result.dataQualityStatus());
        assertEquals(7L, result.data().attendance().getEmployeeId());
        assertEquals("ANNUAL", result.data().leaveBalances().getFirst().leaveType());
        assertEquals(20L, result.data().payslip().id());
        verify(attendanceQueryService).myBalances(7L, 2026);
        verify(salaryQueryService).myPayslips(7L);
    }

    @SuppressWarnings("unchecked")
    private ReportDashboardService service(boolean withGateways) {
        ObjectProvider<ReportEmployeeDimensionGateway> employeeProvider = mock(ObjectProvider.class);
        ObjectProvider<ReportDepartureStatisticsGateway> departureProvider = mock(ObjectProvider.class);
        ObjectProvider<ReportPendingApprovalGateway> approvalProvider = mock(ObjectProvider.class);
        if (withGateways) {
            when(employeeProvider.getIfAvailable()).thenReturn(employeeGateway);
            when(departureProvider.getIfAvailable()).thenReturn(departureGateway);
            when(approvalProvider.getIfAvailable()).thenReturn(approvalGateway);
        }
        return new ReportDashboardServiceImpl(departmentMapper, issueMapper, attendanceService,
                attendanceQueryService, salaryQueryService, salaryReportQueryService,
                employeeProvider, departureProvider, approvalProvider);
    }

    private ReportEmployeeDimensionSource employee(Long id, Long departmentId, String status, LocalDate entryDate) {
        return new ReportEmployeeDimensionSource(id, "E" + id, "员工" + id, departmentId,
                status, entryDate, 1L);
    }

    private ConfirmedMonthlySummary attendance(Long employeeId, String status, int late, int early,
                                                String absenceDays) {
        return ConfirmedMonthlySummary.builder().sourceId(employeeId).employeeId(employeeId)
                .summaryMonth("2026-07").status(status).lateCount(late).earlyLeaveCount(early)
                .absenceDays(new BigDecimal(absenceDays)).build();
    }

    private ConfirmedMonthlySummary attendanceForMonth(Long employeeId, String month) {
        return ConfirmedMonthlySummary.builder().sourceId(employeeId).employeeId(employeeId)
                .summaryMonth(month).status("CONFIRMED").lateCount(0).earlyLeaveCount(0)
                .absenceDays(BigDecimal.ZERO).build();
    }

    private ConfirmedMonthlySummary departmentAttendance(Long employeeId, int late, String leaveDays,
                                                          String workDays, String actualDays,
                                                          String overtimeHours) {
        return ConfirmedMonthlySummary.builder().sourceId(employeeId).employeeId(employeeId)
                .summaryMonth("2026-07").status("CONFIRMED").lateCount(late).earlyLeaveCount(0)
                .workDays(new BigDecimal(workDays)).actualWorkDays(new BigDecimal(actualDays))
                .leaveDays(new BigDecimal(leaveDays)).absenceDays(BigDecimal.ZERO)
                .overtimeHours(new BigDecimal(overtimeHours)).build();
    }

    private SalaryCostSource salary(Long employeeId, String status, String gross) {
        return SalaryCostSource.builder().batchId(employeeId + 100).employeeId(employeeId)
                .salaryMonth("2026-07").batchStatus(status).grossSalary(new BigDecimal(gross))
                .netSalary(new BigDecimal(gross)).build();
    }
}
