package com.flowora.hr.modules.salary.service;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class SalaryCalculationRetryPolicy {
    public RetryDecision technicalFailure(int currentRetryCount, boolean automaticAttempt, LocalDateTime now) {
        int retryCount = automaticAttempt ? currentRetryCount + 1 : currentRetryCount;
        if (retryCount >= 3) {
            return new RetryDecision("BLOCKED", retryCount, null);
        }
        int delayMinutes = retryCount == 0 ? 1 : retryCount == 1 ? 5 : 15;
        return new RetryDecision("RETRYING", retryCount, now.plusMinutes(delayMinutes));
    }

    public RetryDecision businessFailure(int currentRetryCount) {
        return new RetryDecision("FAILED", currentRetryCount, null);
    }

    public record RetryDecision(String status, int retryCount, LocalDateTime nextRetryTime) {
    }
}
