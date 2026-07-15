package com.flowora.hr.modules.organization;

import com.flowora.hr.modules.organization.integration.EmployeeOrganizationGateway;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.organization.integration.OrganizationDataScopeGateway;
import com.flowora.hr.modules.organization.integration.ResolvedDataScope;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.organization.vo.DepartmentVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "organization.outbox.publisher-enabled=false")
@Import(OrganizationDatabaseIntegrationTest.IntegrationPorts.class)
@EnabledIfSystemProperty(named = "organization.it", matches = "true")
class OrganizationDatabaseIntegrationTest {
    @Autowired
    private OrganizationQueryService queryService;

    @Test
    void readsSeededDepartmentProjectionFromUnifiedRelations() {
        List<DepartmentVO> roots = queryService.departmentTree(null);
        assertFalse(roots.isEmpty());
        assertTrue(roots.stream().anyMatch(root -> "HQ".equals(root.code())));
        assertTrue(count(roots) >= 6);
    }

    private long count(List<DepartmentVO> departments) {
        return departments.stream().mapToLong(item -> 1 + count(item.children())).sum();
    }

    @TestConfiguration
    static class IntegrationPorts {
        @Bean
        @Primary
        OrganizationDataScopeGateway allDataScope() {
            return permissionCode -> new ResolvedDataScope(true, false, Set.of());
        }

        @Bean
        @Primary
        EmployeeOrganizationGateway emptyEmployeeGateway() {
            return new EmployeeOrganizationGateway() {
                @Override
                public Map<Long, EmployeeSummary> batchSummaries(Collection<Long> employeeIds, LocalDateTime effectiveTime) {
                    return Map.of();
                }

                @Override
                public void validateActiveManager(Long employeeId, LocalDateTime effectiveTime) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public long countActivePositionReferences(Long positionId) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public int reassignDepartmentForMerge(Long sourceDepartmentId, Long targetDepartmentId,
                                                      Collection<Long> employeeIds, LocalDateTime effectiveTime,
                                                      String requestId) {
                    throw new UnsupportedOperationException();
                }
            };
        }
    }
}
