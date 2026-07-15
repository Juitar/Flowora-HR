package com.flowora.hr.common.security;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Security callers fail closed until the authentication and permission modules are installed. */
@Configuration
class UnavailableSecurityIntegrationConfig {
    @Bean
    @ConditionalOnMissingBean(CurrentUserProvider.class)
    CurrentUserProvider unavailableCurrentUserProvider() {
        return () -> { throw new BusinessException(ErrorCodes.FORBIDDEN, "认证上下文尚未接入"); };
    }

    @Bean
    @ConditionalOnMissingBean(BusinessResourceAuthorization.class)
    BusinessResourceAuthorization unavailableBusinessResourceAuthorization() {
        return (user, businessType, businessId, action) -> false;
    }
}
