package com.flowora.hr.common.security;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean; import org.springframework.context.annotation.Bean; import org.springframework.context.annotation.Configuration;
@Configuration class DevelopmentBusinessResourceAuthorization { @Bean @ConditionalOnMissingBean(BusinessResourceAuthorization.class) BusinessResourceAuthorization businessResourceAuthorization(){ return (user,type,id,action)->true; } }
