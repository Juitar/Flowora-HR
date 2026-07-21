package com.flowora.hr.modules.salary.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDateTime;

public record SalaryCalculationAttemptView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                           Integer attemptNo, String triggerType, String status,
                                           String failureType, String errorCode, String errorMessage,
                                           String handlingRemark, LocalDateTime startedTime,
                                           LocalDateTime finishedTime,
                                           @JsonSerialize(using = ToStringSerializer.class) Long operatorId) {
}
