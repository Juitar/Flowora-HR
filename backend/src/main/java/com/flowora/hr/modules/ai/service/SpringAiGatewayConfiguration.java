package com.flowora.hr.modules.ai.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Optional;

@Configuration
@ConditionalOnProperty(name = "ai.gateway.enabled", havingValue = "true")
@ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "openai-sdk")
class SpringAiGatewayConfiguration {
    @Bean
    LlmGateway springAiLlmGateway(ChatClient.Builder builder,
                                  @Value("${spring.ai.openai-sdk.base-url}") String baseUrl,
                                  @Value("${spring.ai.openai-sdk.api-key}") String apiKey,
                                  @Value("${spring.ai.openai-sdk.chat.options.model}") String model,
                                  AiRuntimeSettings settings) {
        if (baseUrl.contains("api.deepseek.com")) {
            return new DeepSeekLlmGateway(baseUrl, apiKey, model, settings.modelTimeout());
        }
        ChatClient client = builder.build();
        return new LlmGateway() {
            @Override
            public void stream(String requestId, String prompt, java.util.function.Consumer<String> onDelta,
                               java.util.function.Consumer<Throwable> onError, Runnable onComplete) {
                client.prompt(prompt).stream().content().subscribe(onDelta, onError, onComplete);
            }

            @Override
            public void streamWithSystemEvents(String requestId, String systemPrompt, String userPrompt,
                                               java.util.function.Consumer<Delta> onDelta,
                                               java.util.function.Consumer<Throwable> onError, Runnable onComplete) {
                client.prompt().system(systemPrompt).user(userPrompt).stream().content().timeout(settings.modelTimeout())
                        .subscribe(content -> onDelta.accept(new Delta(content, Delta.Type.ANSWER)), onError, onComplete);
            }

            @Override
            public Optional<String> complete(String requestId, String systemPrompt, String userPrompt) {
                try {
                    return Optional.ofNullable(client.prompt().system(systemPrompt).user(userPrompt).call().content());
                } catch (RuntimeException ignored) {
                    return Optional.empty();
                }
            }
        };
    }
}
