package com.flowora.hr.modules.organization.integration;

import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportOrganizationGatewayAdapterTests {
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolvesFrozenDepartmentNamesInAsyncThreadWithoutHttpSecurityContext() throws Exception {
        OrganizationQueryService organizations = mock(OrganizationQueryService.class);
        Set<Long> departmentIds = Set.of(10L, 20L);
        LocalDateTime effectiveTime = LocalDateTime.of(2026, 6, 30, 23, 59, 59);
        when(organizations.reportDepartmentNames(departmentIds, effectiveTime))
                .thenReturn(Map.of(10L, "研发部", 20L, "财务部"));
        ReportOrganizationGatewayAdapter adapter = new ReportOrganizationGatewayAdapter(organizations);

        try (var executor = Executors.newSingleThreadExecutor()) {
            Map<Long, String> result = executor.submit(() -> {
                assertEquals(null, SecurityContextHolder.getContext().getAuthentication());
                return adapter.departmentNames(departmentIds, effectiveTime, 7L);
            }).get();

            assertEquals("研发部", result.get(10L));
            assertEquals("财务部", result.get(20L));
        }
        verify(organizations).reportDepartmentNames(departmentIds, effectiveTime);
        verify(organizations, never()).departmentTree(org.mockito.ArgumentMatchers.any());
    }
}
