package com.flowora.hr.modules.salary.dto;

public record SalaryCalculationCommand(
        Long batchId,
        Long operatorId,
        Integer expectedVersion,
        String triggerType,
        String handlingRemark,
        String requestId
) {
}
