package com.flowora.hr.modules.salary.integration;

/** 认证模块 SecondFactorService.consume(...) 的薪资消费侧适配端口。 */
public interface SalarySecondFactorGateway {
    void consume(String ticket, Long userId, String purpose, Long businessId);
}
