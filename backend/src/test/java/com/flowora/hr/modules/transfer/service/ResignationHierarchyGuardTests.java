package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.EmployeeLifecycleSnapshot;
import com.flowora.hr.modules.transfer.integration.TransferActorProvider;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ResignationHierarchyGuardTests {
    @Test
    void rejectsTheRequesterAsTheTarget() {
        assertForbidden(1L, 1L, employees -> { });
    }

    @Test
    void rejectsAColleagueWithTheSameDirectManager() {
        assertForbidden(1L, 2L, employees -> {
            when(employees.lifecycleSnapshot(1L)).thenReturn(snapshot(1L, 10L));
            when(employees.lifecycleSnapshot(2L)).thenReturn(snapshot(2L, 10L));
        });
    }

    @Test
    void rejectsTheDirectManager() {
        assertForbidden(1L, 10L, employees -> {
            when(employees.lifecycleSnapshot(1L)).thenReturn(snapshot(1L, 10L));
            when(employees.lifecycleSnapshot(10L)).thenReturn(snapshot(10L, 20L));
        });
    }

    @Test
    void rejectsAnHigherLevelManager() {
        assertForbidden(1L, 20L, employees -> {
            when(employees.lifecycleSnapshot(1L)).thenReturn(snapshot(1L, 10L));
            when(employees.lifecycleSnapshot(10L)).thenReturn(snapshot(10L, 20L));
            when(employees.lifecycleSnapshot(20L)).thenReturn(snapshot(20L, null));
        });
    }

    private void assertForbidden(Long requesterId, Long targetId, java.util.function.Consumer<EmployeeQueryService> arrange) {
        EmployeeQueryService employees = mock(EmployeeQueryService.class);
        TransferActorProvider actor = mock(TransferActorProvider.class);
        when(actor.employeeId()).thenReturn(requesterId);
        arrange.accept(employees);

        assertThatThrownBy(() -> new ResignationHierarchyGuard(employees, actor).assertAllowed(targetId, "INVOLUNTARY"))
                .isInstanceOf(BusinessException.class);
    }

    private EmployeeLifecycleSnapshot snapshot(Long employeeId, Long directReportId) {
        return new EmployeeLifecycleSnapshot(employeeId, "E" + employeeId, 1, 1, 1L, 1L, null,
                directReportId, null, 1, 1, null, null, null, null);
    }
}
