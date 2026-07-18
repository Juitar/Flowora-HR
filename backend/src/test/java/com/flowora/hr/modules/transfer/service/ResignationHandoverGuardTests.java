package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.EmployeeLifecycleSnapshot;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ResignationHandoverGuardTests {
    @Test
    void rejectsHandoverEmployeeFromAnotherDepartment() {
        EmployeeQueryService employees = mock(EmployeeQueryService.class);
        when(employees.lifecycleSnapshot(1L)).thenReturn(snapshot(1L, 10L, 1));
        when(employees.lifecycleSnapshot(2L)).thenReturn(snapshot(2L, 20L, 1));

        assertThatThrownBy(() -> new ResignationHandoverGuard(employees).assertEligible(1L, 2L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("交接人必须是该员工所在部门的在职员工");
    }

    @Test
    void acceptsActiveHandoverEmployeeFromTheSameDepartment() {
        EmployeeQueryService employees = mock(EmployeeQueryService.class);
        when(employees.lifecycleSnapshot(1L)).thenReturn(snapshot(1L, 10L, 1));
        when(employees.lifecycleSnapshot(2L)).thenReturn(snapshot(2L, 10L, 2));

        new ResignationHandoverGuard(employees).assertEligible(1L, 2L);
    }

    private EmployeeLifecycleSnapshot snapshot(Long employeeId, Long departmentId, Integer status) {
        return new EmployeeLifecycleSnapshot(employeeId, "E" + employeeId, status, 1, departmentId, null, null, null, null, 1, 1, null, null, null, null);
    }
}
