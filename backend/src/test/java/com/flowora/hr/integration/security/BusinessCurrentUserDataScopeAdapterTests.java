package com.flowora.hr.integration.security;

import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.report.dto.ReportDataQualityScope;
import com.flowora.hr.modules.report.service.ReportDataQualityQueryService;
import com.flowora.hr.modules.report.service.ReportExportQueryService;
import com.flowora.hr.modules.salary.service.SalaryBatchScopeQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BusinessCurrentUserDataScopeAdapterTests {
    private final CurrentUserProvider users = mock(CurrentUserProvider.class);
    private final DataScopeApplicationService scopes = mock(DataScopeApplicationService.class);
    private final EmployeeScopeProjectionService employees = mock(EmployeeScopeProjectionService.class);
    private final SalaryBatchScopeQueryService salaryBatches = mock(SalaryBatchScopeQueryService.class);
    private final ReportExportQueryService reportExports = mock(ReportExportQueryService.class);
    private final ReportDataQualityQueryService qualityIssues = mock(ReportDataQualityQueryService.class);
    private BusinessCurrentUserDataScopeAdapter adapter;

    @BeforeEach
    void setUp() {
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "E100", Set.of()));
        adapter = new BusinessCurrentUserDataScopeAdapter(
                users, scopes, employees, salaryBatches, reportExports, qualityIssues);
    }

    @Test
    void selfScopeNeverAcceptsAnotherEmployee() {
        when(scopes.resolve(any())).thenReturn(context("SELF", Set.of()));

        assertThat(adapter.resolveEmployeeScope("att:record:view", List.of())).containsExactly(100L);
        assertThatThrownBy(() -> adapter.resolveEmployeeScope("att:record:view", List.of(200L)))
                .isInstanceOf(com.flowora.hr.common.exception.BusinessException.class);
    }

    @Test
    void departmentScopeExpandsOnlyEmployeesOwnedByTheEmployeeModule() {
        when(scopes.resolve(any())).thenReturn(context("DEPARTMENT_AND_DESCENDANTS", Set.of(20L, 21L)));
        when(employees.findActiveEmployeeIds(Set.of(20L, 21L))).thenReturn(List.of(100L, 101L));

        assertThat(adapter.resolveEmployeeScope("report:dept:view", List.of()))
                .containsExactly(100L, 101L);
        assertThat(adapter.resolveDepartmentScope("report:dept:view", List.of()))
                .containsExactly(20L, 21L);
    }

    @Test
    void financeDataQualityScopeIsLimitedToSalaryDomain() {
        when(scopes.resolve(any())).thenReturn(context("SALARY_RELATED", Set.of()));

        assertThat(adapter.resolveDataQualityDomains(List.of())).containsExactly("SALARY");
        assertThat(adapter.resolveDataQualityDomains(List.of("ATTENDANCE"))).isEmpty();
    }

    @Test
    void batchAccessRequiresEveryMemberToBeInsideTheResolvedScope() {
        when(salaryBatches.employeeIds(900L)).thenReturn(List.of(100L, 101L));
        when(scopes.resolve(any())).thenReturn(context("SELF", Set.of()));

        assertThat(adapter.canAccessBatch("salary:batch:audit", 900L)).isFalse();
    }

    @Test
    void exportAndQualityMutationsUseBusinessOwnerQueries() {
        when(reportExports.isOwnedBy(700L, 10L)).thenReturn(true);
        when(qualityIssues.scope(800L)).thenReturn(Optional.of(
                new ReportDataQualityScope("ATTENDANCE", 100L, 20L)));
        when(scopes.resolve(any())).thenReturn(context("ALL", Set.of()));

        assertThat(adapter.canAccessExportTask(700L)).isTrue();
        assertThat(adapter.canManageQualityIssue(800L)).isTrue();
    }

    private DataScopeContext context(String type, Set<Long> departments) {
        return new DataScopeContext(true, type, Set.of(), departments, 1, null);
    }
}
