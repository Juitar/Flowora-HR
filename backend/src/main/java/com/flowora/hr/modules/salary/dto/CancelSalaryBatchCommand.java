package com.flowora.hr.modules.salary.dto;

public record CancelSalaryBatchCommand(Long batchId, Integer expectedVersion, String reason,
                                       String requestId, Long operatorId) {
}
