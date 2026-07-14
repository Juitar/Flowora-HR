package com.flowora.hr.common.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

@Configuration
class DevelopmentCurrentUserProvider {
    @Bean
    @ConditionalOnMissingBean(CurrentUserProvider.class)
    CurrentUserProvider currentUserProvider() {
        return () -> new CurrentUser(1L, 1L, "developer", Set.of("*"));
    }
}
