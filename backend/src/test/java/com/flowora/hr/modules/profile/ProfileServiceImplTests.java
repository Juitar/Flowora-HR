package com.flowora.hr.modules.profile;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.profile.entity.SysUserPreference;
import com.flowora.hr.modules.profile.mapper.SysUserPreferenceMapper;
import com.flowora.hr.modules.profile.service.ProfileDataFacade;
import com.flowora.hr.modules.profile.service.impl.ProfileServiceImpl;
import com.flowora.hr.modules.profile.vo.ProfilePayslipListView;
import com.flowora.hr.modules.attendance.facade.MyMonthlyAttendanceSummary;
import com.flowora.hr.modules.attendance.facade.MyMonthlyAttendanceSummaryFacade;
import com.flowora.hr.modules.salary.service.SalaryPayslipService;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import com.flowora.hr.modules.salary.vo.SalaryPayslipView;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.attendance.vo.AttendanceRecordView;
import com.flowora.hr.modules.attendance.vo.LeaveBalanceView;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.salary.vo.PayslipListView;
import com.flowora.hr.modules.system.service.AuditService;
import com.flowora.hr.modules.system.service.LoginLogQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProfileServiceImplTests {
    private final CurrentUserProvider users = mock(CurrentUserProvider.class);
    private final ProfileDataFacade data = mock(ProfileDataFacade.class);
    private final SysUserPreferenceMapper preferences = mock(SysUserPreferenceMapper.class);
    private final AuditService audit = mock(AuditService.class);
    private final LoginLogQueryService loginLogs = mock(LoginLogQueryService.class);
    private final AttendanceQueryService attendanceQueries = mock(AttendanceQueryService.class);
    private final MyMonthlyAttendanceSummaryFacade monthlySummaries = mock(MyMonthlyAttendanceSummaryFacade.class);
    private final SalaryQueryService salaryQueries = mock(SalaryQueryService.class);
    private final SalaryPayslipService salaryPayslips = mock(SalaryPayslipService.class);
    private ProfileServiceImpl service;

    @BeforeEach
    void setUp() {
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "employee-10", Set.of("profile:me:view")));
        service = new ProfileServiceImpl(users, data, preferences, audit, loginLogs, attendanceQueries, monthlySummaries, salaryQueries, salaryPayslips);
    }

    @Test
    void readsOnlyTheEmployeeBoundToTheCurrentUser() {
        when(data.profile(100L)).thenReturn(Map.of("employeeId", 100L));

        assertEquals(100L, service.profile().get("employeeId"));
        verify(data).profile(100L);
        verify(data, never()).profile(argThat(id -> !Long.valueOf(100L).equals(id)));
    }

    @Test
    void degradesDashboardWhenAnEmployeeFacadeFails() {
        when(data.profile(100L)).thenThrow(new IllegalStateException("employee unavailable"));

        Map<String, Object> dashboard = service.dashboard();

        assertTrue(((List<String>) dashboard.get("degradedCards")).contains("profile"));
    }

    @Test
    void serializesLargePayslipIdsAsStringsForTheListAndDetailResponses() throws Exception {
        long payslipId = 2078487206035177473L;
        when(salaryQueries.myPayslips(100L)).thenReturn(List.of(
                new PayslipListView(payslipId, "2026-07", BigDecimal.valueOf(8900), "PUBLISHED", null)));
        when(salaryPayslips.viewMine(payslipId, 100L, 10L, "ticket-1")).thenReturn(
                new SalaryPayslipView(payslipId, 100L, "2026-07", BigDecimal.valueOf(10000),
                        BigDecimal.valueOf(1000), BigDecimal.valueOf(100), BigDecimal.valueOf(8900),
                        "READ", null, List.of()));

        ObjectMapper objectMapper = new ObjectMapper();
        JsonNode list = objectMapper.readTree(objectMapper.writeValueAsString(service.payslips(2026)));
        JsonNode detail = objectMapper.readTree(objectMapper.writeValueAsString(service.payslip(payslipId, "ticket-1")));

        assertEquals("2078487206035177473", list.get(0).path("id").asText());
        assertTrue(list.get(0).path("id").isTextual());
        assertEquals(list.get(0).path("id").asText(), detail.path("payslipId").asText());
        assertTrue(detail.path("payslipId").isTextual());
        assertEquals("100", detail.path("employeeId").asText());
        assertTrue(detail.path("employeeId").isTextual());
        verify(salaryPayslips).viewMine(payslipId, 100L, 10L, "ticket-1");
        verify(audit).record(argThat(event -> "VIEW_PAYSLIP".equals(event.operation()) && Long.valueOf(10L).equals(event.operatorUserId())));
    }

    @Test
    void readsAttendanceRecordsBalancesAndLeavesFromTheAttendanceService() {
        AttendanceRecordView record = new AttendanceRecordView(1L, 100L, LocalDate.of(2026, 7, 1),
                "IN", null, "NORMAL", null);
        when(attendanceQueries.records(List.of(100L), "2026-07", 1, 31))
                .thenReturn(new PageResult<>(1, 1, 31, List.of(record)));
        when(attendanceQueries.myBalances(100L, 2026))
                .thenReturn(List.of(new LeaveBalanceView("ANNUAL", 2026, BigDecimal.valueOf(80),
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.valueOf(80))));
        when(attendanceQueries.myLeaves(100L, "2026-07", null, 1, 20))
                .thenReturn(new PageResult<>(0, 1, 20, List.of()));
        MyMonthlyAttendanceSummary summary = new MyMonthlyAttendanceSummary(new BigDecimal("21"),
                new BigDecimal("20"), 1, 5, 0, 0, new BigDecimal("1"), new BigDecimal("2"),
                BigDecimal.ZERO, BigDecimal.ZERO, "CONFIRMED");
        when(monthlySummaries.queryMyMonthlySummary(java.time.YearMonth.of(2026, 7))).thenReturn(summary);

        Map<String, Object> result = service.attendance("2026-07");

        assertEquals(List.of(record), result.get("records"));
        assertEquals(1, ((List<?>) result.get("leaveBalances")).size());
        assertEquals(summary, result.get("monthlySummary"));
        verify(monthlySummaries).queryMyMonthlySummary(java.time.YearMonth.of(2026, 7));
    }

    @Test
    void returnsAnEmptyMonthlySummaryForAnUnboundAccountWithoutQueryingAttendanceData() {
        when(users.currentUser()).thenReturn(new CurrentUser(10L, null, "unbound", Set.of()));
        when(monthlySummaries.queryMyMonthlySummary(java.time.YearMonth.of(2026, 7))).thenReturn(null);

        Map<String, Object> result = service.attendance("2026-07");

        assertEquals(List.of(), result.get("records"));
        assertEquals(List.of(), result.get("leaveBalances"));
        assertNull(result.get("monthlySummary"));
        verifyNoInteractions(attendanceQueries);
    }

    @Test
    void propagatesMonthlyFacadeFailuresInsteadOfReturningAnotherEmployeesData() {
        when(monthlySummaries.queryMyMonthlySummary(java.time.YearMonth.of(2026, 7)))
                .thenThrow(new IllegalStateException("attendance unavailable"));

        assertThrows(IllegalStateException.class, () -> service.attendance("2026-07"));
        verify(monthlySummaries).queryMyMonthlySummary(java.time.YearMonth.of(2026, 7));
        verifyNoInteractions(attendanceQueries);
    }

    @Test
    void readsPayslipListFromTheSalaryServiceForTheRequestedYear() {
        when(salaryQueries.myPayslips(100L)).thenReturn(List.of(
                new PayslipListView(8L, "2026-07", BigDecimal.valueOf(8900), "PUBLISHED", null),
                new PayslipListView(7L, "2025-12", BigDecimal.valueOf(8000), "READ", null)));

        List<ProfilePayslipListView> result = service.payslips(2026);

        assertEquals(1, result.size());
        assertEquals("8", result.getFirst().id());
        assertEquals("PUBLISHED", result.getFirst().publishStatus());
    }

    @Test
    void rejectsLockedFieldsBeforeCallingEmployeeModule() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.updateEditable(Map.of("departmentId", 2L), 1));

        assertTrue(exception.getMessage().contains("不可修改"));
        verify(data, never()).updateEditableInfo(anyLong(), anyMap(), any());
    }

    @Test
    void forwardsOnlyDocumentedEditableFieldsWithTheExpectedVersion() {
        Map<String, Object> fields = Map.of(
                "email", "employee@example.com",
                "currentAddress", "杭州市西湖区",
                "birthday", "1995-05-20",
                "emergencyContact", "张先生",
                "emergencyPhone", "13800000000");

        service.updateEditable(fields, 3);

        verify(data).updateEditableInfo(100L, fields, 3);
    }

    @Test
    void rejectsLegacyAddressAlias() {
        assertThrows(BusinessException.class,
                () -> service.updateEditable(Map.of("address", "legacy"), 1));
        verify(data, never()).updateEditableInfo(anyLong(), anyMap(), any());
    }

    @Test
    void rejectsStalePreferenceVersion() {
        SysUserPreference stored = new SysUserPreference();
        stored.setUserId(10L); stored.setVersion(2); stored.setIsDeleted(0);
        SysUserPreference request = new SysUserPreference();
        request.setVersion(1);
        when(preferences.selectOne(any())).thenReturn(stored);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.preference(request));

        assertTrue(exception.getMessage().contains("已被更新"));
        verify(preferences, never()).updateById(any(SysUserPreference.class));
    }
}
