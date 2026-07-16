package com.flowora.hr.modules.ai.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "ai.gateway.enabled", havingValue = "true")
@ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "openai-sdk")
class SpringAiGatewayConfiguration {
    @Bean
    LlmGateway springAiLlmGateway(ChatClient.Builder builder,
                                  @Value("${spring.ai.openai-sdk.base-url}") String baseUrl,
                                  @Value("${spring.ai.openai-sdk.api-key}") String apiKey,
                                  @Value("${spring.ai.openai-sdk.chat.options.model}") String model) {
        if (baseUrl.contains("api.deepseek.com")) {
            return new DeepSeekLlmGateway(baseUrl, apiKey, model);
        }
        ChatClient client = builder.build();
        return (requestId, prompt, onDelta, onError, onComplete) -> client.prompt(prompt).stream().content()
                .subscribe(onDelta, onError, onComplete);
    }
}
