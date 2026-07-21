package com.flowora.hr.modules.report.integration;

import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportExportAuthorizationAdapterTests {

    @Test
    void revalidatesHistoricalEmployeeScopeAtTheReportMonthEnd() {
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        DataScopeApplicationService dataScopes = mock(DataScopeApplicationService.class);
        EmployeeScopeProjectionService employees = mock(EmployeeScopeProjectionService.class);
        ReportEmployeeDimensionGateway employeeDimensions = mock(ReportEmployeeDimensionGateway.class);
        LocalDateTime monthEnd = LocalDateTime.of(2026, 6, 30, 23, 59, 59);
        when(identities.findActiveByUserId(7L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(7L, 70L, "HR")));
        when(dataScopes.resolve(org.mockito.ArgumentMatchers.any())).thenReturn(
                new DataScopeContext(true, "ALL", Set.of(), Set.of(), 3, null));
        when(employeeDimensions.query(org.mockito.ArgumentMatchers.any())).thenReturn(List.of(
                employee(9L, 90L, "REGULAR", java.time.LocalDate.of(2025, 1, 1))));

        var adapter = new ReportExportAuthorizationAdapter(
                identities, dataScopes, employees, employeeDimensions);

        assertEquals(List.of(9L), adapter.resolveEmployeeScope(7L, "report:salary:export",
                List.of(9L), monthEnd, "auth-request"));
        ArgumentCaptor<DataScopeResolveRequest> request = ArgumentCaptor.forClass(DataScopeResolveRequest.class);
        verify(dataScopes).resolve(request.capture());
        assertEquals(monthEnd, request.getValue().effectiveTime());
    }

    @Test
    void freezesOnlyEmployeesActiveAtTheReportMonthEnd() {
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        DataScopeApplicationService dataScopes = mock(DataScopeApplicationService.class);
        EmployeeScopeProjectionService employees = mock(EmployeeScopeProjectionService.class);
        ReportEmployeeDimensionGateway employeeDimensions = mock(ReportEmployeeDimensionGateway.class);
        LocalDateTime monthEnd = LocalDateTime.of(2026, 6, 30, 23, 59, 59);
        when(identities.findActiveByUserId(7L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(7L, 70L, "HR")));
        when(dataScopes.resolve(org.mockito.ArgumentMatchers.any())).thenReturn(
                new DataScopeContext(true, "ALL", Set.of(), Set.of(), 3, null));
        when(employees.findEmployeeIds()).thenReturn(List.of(9L, 10L));
        when(employeeDimensions.query(org.mockito.ArgumentMatchers.any())).thenReturn(List.of(
                employee(9L, 90L, "REGULAR", java.time.LocalDate.of(2025, 1, 1)),
                employee(10L, 90L, "REGULAR", java.time.LocalDate.of(2026, 7, 19))));

        var adapter = new ReportExportAuthorizationAdapter(
                identities, dataScopes, employees, employeeDimensions);

        assertEquals(List.of(9L), adapter.resolveEmployeeScope(7L, "report:salary:export",
                List.of(), monthEnd, "create-request"));
    }

    private ReportEmployeeDimensionSource employee(Long id, Long departmentId, String status,
                                                     java.time.LocalDate entryDate) {
        return new ReportEmployeeDimensionSource(id, "E" + id, "员工" + id, departmentId,
                status, entryDate, 1L);
    }
}
