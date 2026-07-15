package com.flowora.hr.common.security;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean; import org.springframework.context.annotation.Bean; import org.springframework.context.annotation.Configuration; import org.springframework.context.annotation.Profile;
@Configuration @Profile("test") class DevelopmentBusinessResourceAuthorization { @Bean @ConditionalOnMissingBean(BusinessResourceAuthorization.class) BusinessResourceAuthorization businessResourceAuthorization(){ return (user,type,id,action)->true; } }
