package com.flowora.hr.modules.organization.integration;

import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.organization.vo.DepartmentVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportOrganizationGatewayAdapterTests {
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolvesHistoricalDepartmentNamesWithoutHttpSecurityContext() {
        SecurityContextHolder.clearContext();
        OrganizationQueryService organizations = mock(OrganizationQueryService.class);
        LocalDateTime effectiveTime = LocalDateTime.of(2026, 7, 31, 23, 59, 59);
        DepartmentVO deletedAfterReportMonth = department(10L, "研发部", List.of());
        DepartmentVO finance = department(20L, "财务部", List.of());
        when(organizations.departmentTree(effectiveTime))
                .thenReturn(List.of(deletedAfterReportMonth, finance));
        ReportOrganizationGatewayAdapter adapter = new ReportOrganizationGatewayAdapter(organizations);

        Map<Long, String> result = adapter.departmentNames(Set.of(10L, 20L),
                effectiveTime, 7L);

        assertEquals("研发部", result.get(10L));
        assertEquals("财务部", result.get(20L));
        verify(organizations).departmentTree(effectiveTime);
    }

    private DepartmentVO department(Long id, String name, List<DepartmentVO> children) {
        return new DepartmentVO(id, name, "D" + id, null, null, "/" + id + "/", 1,
                null, null, 1, null, 0, null, null, children);
    }
}
