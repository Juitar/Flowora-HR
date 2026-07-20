package com.flowora.hr.modules.employee.integration;

import com.flowora.hr.modules.employee.dto.UpdateEmployeeRequest;
import com.flowora.hr.modules.employee.service.EmployeeApplicationService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.EmployeeDetailVO;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeProfileDataFacadeTests {
    @Test
    void exposesEmployeeVersionRequiredByProfileUpdate() {
        EmployeeQueryService queries = mock(EmployeeQueryService.class);
        EmployeeApplicationService applications = mock(EmployeeApplicationService.class);
        EmployeeProfileDataFacade facade = new EmployeeProfileDataFacade(queries, applications);
        when(queries.detailSelf(1001L)).thenReturn(new EmployeeDetailVO(
                1001L, "E1001", 9L, "ACTIVE", 2, LocalDate.of(2026, 1, 5),
                1, 7, null, null, null));

        Map<String, Object> profile = facade.profile(1001L);

        assertThat(profile).containsEntry("version", 7);
        verify(queries).detailSelf(1001L);
    }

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
