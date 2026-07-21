package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.dto.SalaryCalculationCommand;
import com.flowora.hr.modules.salary.entity.SalaryBatch;

public interface SalaryCalculationService {
    SalaryBatch calculate(SalaryCalculationCommand command);
}
