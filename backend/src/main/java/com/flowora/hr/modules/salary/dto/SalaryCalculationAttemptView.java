package com.flowora.hr.modules.salary.dto;

import java.time.LocalDateTime;

public record SalaryCalculationAttemptView(Long id, Integer attemptNo, String triggerType, String status,
                                           String failureType, String errorCode, String errorMessage,
                                           String handlingRemark, LocalDateTime startedTime,
                                           LocalDateTime finishedTime, Long operatorId) {
}
