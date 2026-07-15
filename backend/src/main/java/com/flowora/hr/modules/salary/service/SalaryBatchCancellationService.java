package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.dto.CancelSalaryBatchCommand;
import com.flowora.hr.modules.salary.entity.SalaryBatch;

public interface SalaryBatchCancellationService {
    SalaryBatch cancel(CancelSalaryBatchCommand command);
}
