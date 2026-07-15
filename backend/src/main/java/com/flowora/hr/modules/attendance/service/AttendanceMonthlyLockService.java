package com.flowora.hr.modules.attendance.service;

public interface AttendanceMonthlyLockService {
    void lock(Long employeeId, String summaryMonth, Long salaryBatchId, String requestId);

    void unlock(Long employeeId, String summaryMonth, Long salaryBatchId, String requestId);

    void unlockIfOwned(Long employeeId, String summaryMonth, Long salaryBatchId, String requestId);
}
