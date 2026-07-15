package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.entity.SalaryBatch;

public interface SalaryBatchApprovalService {
    SalaryBatch submit(Long batchId, Long applicantId, Integer expectedVersion, String requestId);
}
