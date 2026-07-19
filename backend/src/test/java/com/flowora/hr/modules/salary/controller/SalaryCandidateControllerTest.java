package com.flowora.hr.modules.salary.controller;

import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.employee.service.SalaryEmployeeCandidateQueryService;
import com.flowora.hr.modules.employee.vo.SalaryEmployeeCandidateVO;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalaryCandidateControllerTest {

    @Test
    void delegatesEmployeeCandidatesToSalaryScopedService() {
        SalaryEmployeeCandidateQueryService candidates = mock(SalaryEmployeeCandidateQueryService.class);
        OrganizationQueryService organizations = mock(OrganizationQueryService.class);
        PageResult<SalaryEmployeeCandidateVO> expected = new PageResult<>(0, 1, 20, List.of());
        when(candidates.salaryCandidates("许文博", List.of(), 1, 20)).thenReturn(expected);

        var result = new SalaryCandidateController(candidates, organizations)
                .employees("许文博", null, 1, 20);

        assertEquals(expected, result.getData());
        verify(candidates).salaryCandidates("许文博", List.of(), 1, 20);
    }

    @Test
    void employeeCandidatesRequireSalaryCandidatePermissions() throws NoSuchMethodException {
        Method method = SalaryCandidateController.class.getMethod("employees",
                String.class, List.class, long.class, long.class);

        assertEquals("hasAnyAuthority('salary:account:manage','salary:batch:create')",
                method.getAnnotation(PreAuthorize.class).value());
    }
}
