package com.flowora.hr.modules.ai.service;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "ai.gateway.enabled", havingValue = "true")
class AiGatewayActivationConfiguration {

    @Bean
    static BeanFactoryPostProcessor aiGatewayCredentialValidator(Environment environment) {
        return beanFactory -> {
            if (!"openai-sdk".equals(environment.getProperty("spring.ai.model.chat"))) {
                throw new IllegalStateException("AI 已启用，但未设置 AI_CHAT_MODEL=openai-sdk");
            }
            if (!StringUtils.hasText(environment.getProperty("spring.ai.openai-sdk.api-key"))) {
                throw new IllegalStateException("AI 已启用，但未配置 OPENAI_API_KEY");
            }
        };
    }
}
