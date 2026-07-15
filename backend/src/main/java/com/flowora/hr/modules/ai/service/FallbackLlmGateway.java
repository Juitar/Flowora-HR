package com.flowora.hr.modules.ai.service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean; import org.springframework.context.annotation.Bean; import org.springframework.context.annotation.Configuration;
@Configuration class FallbackLlmGateway { @Bean @ConditionalOnMissingBean(LlmGateway.class) LlmGateway llmGateway(){return (id,prompt,delta,error,complete)->{delta.accept("当前 AI 模型未配置，已记录你的问题：");delta.accept(prompt);delta.accept("。请在业务页面确认实时数据后继续操作。");complete.run();};} }
