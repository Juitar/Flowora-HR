package com.flowora.hr.modules.salary.dto;

import java.util.List;

public record CreateSalaryBatchCommand(
        String salaryMonth,
        String batchName,
        String businessCode,
        String employeeScope,
        List<Long> employeeIds,
        Long creatorId,
        String requestId
) {
}
