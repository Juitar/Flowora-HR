package com.flowora.hr.modules.salary.service;

public interface SalaryBatchCalculationLock {
    String acquire(Long batchId);

    void release(Long batchId, String token);
}
