package com.flowora.hr.modules.profile.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Keeps salary details closed until the authentication module contributes the
 * real second-factor verification implementation.
 */
@Configuration
class DevelopmentPayslipVerificationService {
    @Bean
    @ConditionalOnMissingBean(PayslipVerificationService.class)
    PayslipVerificationService payslipVerificationService() {
        return (userId, payslipId) -> false;
    }
}
