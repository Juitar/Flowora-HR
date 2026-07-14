package com.flowora.hr.modules.notification.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Optional;

@Configuration
class DevelopmentNotificationRecipientResolver {
    @Bean
    @ConditionalOnMissingBean(NotificationRecipientResolver.class)
    NotificationRecipientResolver notificationRecipientResolver() {
        return ignored -> Optional.empty();
    }
}
