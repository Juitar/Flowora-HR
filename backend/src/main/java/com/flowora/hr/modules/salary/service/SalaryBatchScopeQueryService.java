package com.flowora.hr.modules.salary.service;

import java.util.List;

public interface SalaryBatchScopeQueryService {
    List<Long> employeeIds(Long batchId);
}
