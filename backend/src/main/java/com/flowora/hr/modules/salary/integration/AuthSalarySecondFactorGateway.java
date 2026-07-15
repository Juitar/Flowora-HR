package com.flowora.hr.modules.salary.integration;

import com.flowora.hr.modules.auth.service.SecondFactorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Adapts the salary module's verification port to the auth module's public service. */
@Component
@RequiredArgsConstructor
public class AuthSalarySecondFactorGateway implements SalarySecondFactorGateway {
    private final SecondFactorService secondFactorService;

    @Override
    public void consume(String ticket, Long userId, String purpose, Long businessId) {
        secondFactorService.consume(ticket, userId, purpose, businessId);
    }
}
