package com.flowora.hr.modules.organization.integration;

import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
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
    void resolvesFrozenDepartmentNamesWithoutHttpSecurityContext() {
        SecurityContextHolder.clearContext();
        OrganizationQueryService organizations = mock(OrganizationQueryService.class);
        when(organizations.reportDepartmentNames(Set.of(10L, 20L)))
                .thenReturn(Map.of(10L, "研发部", 20L, "财务部"));
        ReportOrganizationGatewayAdapter adapter = new ReportOrganizationGatewayAdapter(organizations);

        Map<Long, String> result = adapter.departmentNames(Set.of(10L, 20L),
                LocalDateTime.of(2026, 7, 31, 23, 59, 59), 7L);

        assertEquals("研发部", result.get(10L));
        assertEquals("财务部", result.get(20L));
        verify(organizations).reportDepartmentNames(Set.of(10L, 20L));
    }
}
