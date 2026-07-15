package com.flowora.hr.modules.salary.integration;

import com.flowora.hr.modules.auth.service.SecondFactorService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuthSalarySecondFactorGatewayTests {
    @Test
    void delegatesTicketConsumptionToThePublicAuthService() {
        SecondFactorService auth = mock(SecondFactorService.class);
        SalarySecondFactorGateway gateway = new AuthSalarySecondFactorGateway(auth);

        gateway.consume("ticket-1", 9L, "PAYSLIP_VIEW", 88L);

        verify(auth).consume("ticket-1", 9L, "PAYSLIP_VIEW", 88L);
    }
}
