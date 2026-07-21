package com.flowora.hr.modules.attendance.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.attendance.dto.AttendanceGroupCommand;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.AttendanceEmployeeCandidateVO;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.organization.vo.AttendanceDepartmentCandidateVO;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EmployeeAttendanceGroupMemberResolverTests {
    @Test
    void expandsAuthorizedDepartmentAndEmployeeScopes() {
        EmployeeQueryService employees = mock(EmployeeQueryService.class);
        OrganizationQueryService organizations = mock(OrganizationQueryService.class);
        when(employees.attendanceCandidates(any(), any(), anyLong(), anyLong())).thenReturn(new PageResult<>(2, 1, 200,
                List.of(employee(1L, 10L), employee(2L, 20L))));
        when(organizations.attendanceDepartmentCandidates(any(), any(), anyLong(), anyLong()))
                .thenReturn(new PageResult<>(1, 1, 200,
                        List.of(new AttendanceDepartmentCandidateVO(10L, "研发部", "ACTIVE"))));

        var result = new EmployeeAttendanceGroupMemberResolver(employees, organizations)
                .resolve(List.of(scope("DEPARTMENT", 10L), scope("EMPLOYEE", 2L)), 9L);

        assertEquals(List.of(1L, 2L), result.stream().map(ResolvedAttendanceGroupMember::employeeId).toList());
    }

    @Test
    void rejectsDepartmentOutsideAuthorizedCandidates() {
        EmployeeQueryService employees = mock(EmployeeQueryService.class);
        OrganizationQueryService organizations = mock(OrganizationQueryService.class);
        when(organizations.attendanceDepartmentCandidates(any(), any(), anyLong(), anyLong()))
                .thenReturn(new PageResult<>(0, 1, 200, List.of()));
        var resolver = new EmployeeAttendanceGroupMemberResolver(employees, organizations);

        assertThrows(BusinessException.class, () -> resolver.resolve(List.of(scope("DEPARTMENT", 99L)), 9L));
    }

    private AttendanceEmployeeCandidateVO employee(Long id, Long departmentId) {
        return new AttendanceEmployeeCandidateVO(id, "E" + id, "员工" + id, departmentId, "部门", 2);
    }

    private AttendanceGroupCommand.Scope scope(String type, Long id) {
        AttendanceGroupCommand.Scope scope = new AttendanceGroupCommand.Scope();
        scope.setScopeType(type);
        scope.setScopeId(id);
        scope.setEffectiveStartDate(LocalDate.of(2026, 7, 1));
        return scope;
    }
}
