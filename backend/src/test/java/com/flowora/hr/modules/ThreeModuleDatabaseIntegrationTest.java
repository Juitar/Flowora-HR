package com.flowora.hr.modules;

import com.flowora.hr.modules.employee.service.EmployeeApplicationService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.organization.integration.EmployeeOrganizationGateway;
import com.flowora.hr.modules.organization.service.OrganizationEmployeeRelationApplicationService;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.transfer.service.TransferEffectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.mock.mockito.MockBean;
import com.flowora.hr.modules.transfer.service.impl.TransferExportWorker;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Real three-module wiring test. Run only against a personal cloud schema. */
@SpringBootTest(properties = "spring.profiles.active=integration-test")
@EnabledIfSystemProperty(named = "three-module.it", matches = "true")
class ThreeModuleDatabaseIntegrationTest {

    @MockBean
    private TransferExportWorker transferExportWorker;
    @Autowired JdbcTemplate jdbc;
    @Autowired EmployeeOrganizationGateway employeeGateway;
    @Autowired EmployeeQueryService employeeQuery;
    @Autowired EmployeeApplicationService employeeApplication;
    @Autowired OrganizationQueryService organizationQuery;
    @Autowired OrganizationEmployeeRelationApplicationService relationApplication;
    @Autowired TransferEffectService transferEffect;

    @Test
    void loadsFlywaySchemaAndRealModulePorts() {
        assertNotNull(jdbc.getDataSource());
        assertNotNull(employeeQuery);
        assertNotNull(employeeApplication);
        assertNotNull(organizationQuery);
        assertNotNull(relationApplication);
        assertNotNull(transferEffect);
        assertFalse(employeeGateway.getClass().getSimpleName().contains("Unavailable"));
    }
}
