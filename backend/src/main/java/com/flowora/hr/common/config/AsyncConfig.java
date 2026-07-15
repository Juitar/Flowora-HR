package com.flowora.hr.common.config;
import org.springframework.context.annotation.*; import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor; import org.springframework.security.task.DelegatingSecurityContextAsyncTaskExecutor;
@Configuration public class AsyncConfig {
 @Bean(name="taskExecutor") AsyncTaskExecutor taskExecutor(){ThreadPoolTaskExecutor executor=new ThreadPoolTaskExecutor();executor.setCorePoolSize(2);executor.setMaxPoolSize(8);executor.setQueueCapacity(200);executor.setThreadNamePrefix("flowora-async-");executor.initialize();return new DelegatingSecurityContextAsyncTaskExecutor(executor);}
}
