package com.flowora.hr.modules.ai.service;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.image.ImageModel;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration;
import org.springframework.ai.model.openaisdk.autoconfigure.OpenAiSdkChatAutoConfiguration;
import org.springframework.ai.model.openaisdk.autoconfigure.OpenAiSdkEmbeddingAutoConfiguration;
import org.springframework.ai.model.openaisdk.autoconfigure.OpenAiSdkImageAutoConfiguration;
import org.springframework.ai.model.tool.autoconfigure.ToolCallingAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SpringAiAutoConfigurationTests {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    OpenAiSdkChatAutoConfiguration.class,
                    OpenAiSdkEmbeddingAutoConfiguration.class,
                    OpenAiSdkImageAutoConfiguration.class,
                    ToolCallingAutoConfiguration.class,
                    ChatClientAutoConfiguration.class));

    @Test
    void startsWithoutOpenAiCredentialsWhenEveryModelIsDisabled() {
        contextRunner
                .withUserConfiguration(SpringAiGatewayConfiguration.class, FallbackLlmGateway.class)
                .withPropertyValues(
                        "ai.gateway.enabled=false",
                        "spring.ai.model.chat=none",
                        "spring.ai.model.embedding=none",
                        "spring.ai.model.image=none",
                        "spring.ai.chat.client.enabled=false")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(ChatModel.class);
                    assertThat(context).doesNotHaveBean(EmbeddingModel.class);
                    assertThat(context).doesNotHaveBean(ImageModel.class);
                    assertThat(context).doesNotHaveBean(ChatClient.Builder.class);
                    assertThat(context).hasSingleBean(LlmGateway.class);
                });
    }

    @Test
    void bindsOpenAiSdkPropertiesWhenTheChatModelIsExplicitlyEnabled() {
        contextRunner
                .withUserConfiguration(FallbackLlmGateway.class, AiGatewayActivationConfiguration.class,
                        SpringAiGatewayConfiguration.class)
                .withPropertyValues(
                        "ai.gateway.enabled=true",
                        "spring.ai.model.chat=openai-sdk",
                        "spring.ai.model.embedding=none",
                        "spring.ai.model.image=none",
                        "spring.ai.chat.client.enabled=true",
                        "spring.ai.openai-sdk.api-key=test-api-key",
                        "spring.ai.openai-sdk.base-url=https://api.openai.com",
                        "spring.ai.openai-sdk.chat.options.model=gpt-4o-mini")
                .withBean(AiRuntimeSettings.class, () -> {
                    AiRuntimeSettings settings = mock(AiRuntimeSettings.class);
                    when(settings.modelTimeout()).thenReturn(java.time.Duration.ofSeconds(10));
                    return settings;
                })
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(ChatModel.class);
                    assertThat(context).hasSingleBean(ChatClient.Builder.class);
                    assertThat(context).hasSingleBean(LlmGateway.class);
                    assertThat(context).doesNotHaveBean(EmbeddingModel.class);
                    assertThat(context).doesNotHaveBean(ImageModel.class);
                });
    }

    @Test
    void failsClearlyWhenOpenAiSdkIsEnabledWithoutCredentials() {
        contextRunner
                .withUserConfiguration(AiGatewayActivationConfiguration.class)
                .withPropertyValues(
                        "ai.gateway.enabled=true",
                        "spring.ai.model.chat=openai-sdk",
                        "spring.ai.model.embedding=none",
                        "spring.ai.model.image=none",
                        "spring.ai.chat.client.enabled=true",
                        "spring.ai.openai-sdk.api-key=")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasMessage("AI 已启用，但未配置 OPENAI_API_KEY");
                });
    }
}
