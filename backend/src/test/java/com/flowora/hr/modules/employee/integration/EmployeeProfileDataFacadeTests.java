package com.flowora.hr.modules.employee.integration;

import com.flowora.hr.modules.employee.dto.UpdateEmployeeRequest;
import com.flowora.hr.modules.employee.service.EmployeeApplicationService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class EmployeeProfileDataFacadeTests {
    @Test
    void delegatesEditableInfoToSelfScopedEmployeeContract() {
        EmployeeQueryService queries = mock(EmployeeQueryService.class);
        EmployeeApplicationService applications = mock(EmployeeApplicationService.class);
        EmployeeProfileDataFacade facade = new EmployeeProfileDataFacade(queries, applications);

        facade.updateEditableInfo(1001L, Map.of("email", "employee@example.com"), 3);

        verify(applications).updateSelf(1001L,
                new UpdateEmployeeRequest(3, Map.of("email", "employee@example.com")));
    }
}
