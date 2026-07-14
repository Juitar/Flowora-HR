package com.flowora.hr.modules.organization.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UnavailableEmployeeOrganizationGatewayTest {
    private final UnavailableEmployeeOrganizationGateway gateway = new UnavailableEmployeeOrganizationGateway();

    @Test
    void permitsEmptyReadWithoutInventingEmployees() {
        assertEquals(Map.of(), gateway.batchSummaries(List.of(), LocalDateTime.now()));
    }

    @Test
    void failsClosedWhenEmployeeDataIsRequired() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> gateway.batchSummaries(List.of(1L), LocalDateTime.now()));
        assertEquals(OrganizationErrorCode.INTEGRATION_UNAVAILABLE, exception.getCode());
    }
}
