package com.flowora.hr.common.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** File resource access fails closed until its owning authorization adapter is installed. */
@Configuration
class UnavailableSecurityIntegrationConfig {
    @Bean
    @ConditionalOnMissingBean(BusinessResourceAuthorization.class)
    BusinessResourceAuthorization unavailableBusinessResourceAuthorization() {
        return (user, businessType, businessId, action) -> false;
    }
}
