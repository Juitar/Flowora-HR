package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.entity.SalaryBatch;

import java.time.LocalDateTime;

public interface SalaryBatchLifecycleService {
    SalaryBatch publish(Long batchId, Integer expectedVersion, LocalDateTime now);

    SalaryBatch markPaid(Long batchId, String paymentReference, Long operatorId,
                         Integer expectedVersion, LocalDateTime now);

    SalaryBatch archive(Long batchId, Integer expectedVersion);
}
