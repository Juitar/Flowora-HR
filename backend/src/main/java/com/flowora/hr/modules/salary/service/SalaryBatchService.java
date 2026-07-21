package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.dto.CreateSalaryBatchCommand;
import com.flowora.hr.modules.salary.entity.SalaryBatch;

public interface SalaryBatchService {
    SalaryBatch create(CreateSalaryBatchCommand command);
}
