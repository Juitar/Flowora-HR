package com.flowora.hr.modules.organization.integration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OrganizationIntegrationFallbackConfig {
    @Bean
    @ConditionalOnMissingBean(EmployeeOrganizationGateway.class)
    EmployeeOrganizationGateway unavailableEmployeeOrganizationGateway() {
        return new UnavailableEmployeeOrganizationGateway();
    }

    @Bean
    @ConditionalOnMissingBean(OrganizationDataScopeGateway.class)
    OrganizationDataScopeGateway unavailableOrganizationDataScopeGateway() {
        return new UnavailableOrganizationDataScopeGateway();
    }
}
