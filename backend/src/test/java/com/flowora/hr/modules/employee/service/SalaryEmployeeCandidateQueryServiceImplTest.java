package com.flowora.hr.modules.employee.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.employee.mapper.EmployeeMapper;
import com.flowora.hr.modules.employee.service.impl.SalaryEmployeeCandidateQueryServiceImpl;
import com.flowora.hr.modules.employee.vo.SalaryEmployeeCandidateVO;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SalaryEmployeeCandidateQueryServiceImplTest {
    @Mock private CurrentUserProvider currentUsers;
    @Mock private DataScopeApplicationService dataScopes;
    @Mock private EmployeeMapper employeeMapper;

    @Test
    void resolvesSalaryPermissionAndReturnsOnlyTheCandidateProjection() {
        var service = service();
        when(currentUsers.currentUser()).thenReturn(new CurrentUser(11L, 22L, "finance", Set.of("salary:batch:create")));
        when(dataScopes.resolve(any())).thenReturn(new DataScopeContext(true, "SALARY_RELATED", Set.of(), Set.of(), 1, null));
        Page<SalaryEmployeeCandidateVO> result = new Page<>(1, 20);
        result.setTotal(1);
        result.setRecords(List.of(new SalaryEmployeeCandidateVO(101L, "E001", "Alice", 10L, "Finance", 2)));
        when(employeeMapper.selectSalaryEmployeeCandidates(any(), eq("Ali"), eq(List.of()))).thenReturn(result);

        var page = service.salaryCandidates("Ali", List.of(), 1, 20);

        assertEquals(1, page.getTotal());
        assertEquals("Alice", page.getRecords().getFirst().name());
        ArgumentCaptor<com.flowora.hr.modules.permission.dto.DataScopeResolveRequest> request = ArgumentCaptor.forClass(com.flowora.hr.modules.permission.dto.DataScopeResolveRequest.class);
        verify(dataScopes).resolve(request.capture());
        assertEquals("salary:batch:create", request.getValue().permissionCode());
        assertEquals("SALARY", request.getValue().moduleCode());
    }

    @Test
    void rejectsAUserWithoutSalaryCandidatePermissionBeforeReadingEmployees() {
        var service = service();
        when(currentUsers.currentUser()).thenReturn(new CurrentUser(11L, 22L, "finance", Set.of()));

        assertThrows(BusinessException.class, () -> service.salaryCandidates(null, List.of(), 1, 20));

        verify(employeeMapper, never()).selectSalaryEmployeeCandidates(any(), any(), any());
    }

    @Test
    void resolvesAccountManageScopeWhenTheCandidatePickerIsUsedForAccountConfiguration() {
        var service = service();
        when(currentUsers.currentUser()).thenReturn(new CurrentUser(11L, 22L, "finance",
                Set.of("salary:account:manage")));
        when(dataScopes.resolve(any())).thenReturn(new DataScopeContext(true, "SALARY_RELATED",
                Set.of(), Set.of(), 1, null));
        Page<SalaryEmployeeCandidateVO> result = new Page<>(1, 20);
        when(employeeMapper.selectSalaryEmployeeCandidates(any(), eq(null), eq(List.of()))).thenReturn(result);

        service.salaryCandidates(null, List.of(), 1, 20);

        ArgumentCaptor<com.flowora.hr.modules.permission.dto.DataScopeResolveRequest> request =
                ArgumentCaptor.forClass(com.flowora.hr.modules.permission.dto.DataScopeResolveRequest.class);
        verify(dataScopes).resolve(request.capture());
        assertEquals("salary:account:manage", request.getValue().permissionCode());
    }

    @Test
    void restrictsDepartmentFiltersToTheResolvedSalaryScope() {
        var service = service();
        when(currentUsers.currentUser()).thenReturn(new CurrentUser(11L, 22L, "finance", Set.of("salary:batch:create")));
        when(dataScopes.resolve(any())).thenReturn(new DataScopeContext(true, "DEPARTMENT", Set.of(10L), Set.of(10L), 1, null));

        assertThrows(BusinessException.class, () -> service.salaryCandidates(null, List.of(20L), 1, 20));

        verify(employeeMapper, never()).selectSalaryEmployeeCandidates(any(), any(), any());
    }

    private SalaryEmployeeCandidateQueryServiceImpl service() {
        return new SalaryEmployeeCandidateQueryServiceImpl(currentUsers, dataScopes, employeeMapper);
    }
}
