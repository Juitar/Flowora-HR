package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.dto.SalaryAdjustmentCommand;
import com.flowora.hr.modules.salary.entity.SalaryAdjustment;

public interface SalaryAdjustmentService {
    SalaryAdjustment add(Long batchId, SalaryAdjustmentCommand command);

    SalaryAdjustment update(Long batchId, Long adjustmentId, SalaryAdjustmentCommand command);

    void delete(Long batchId, Long adjustmentId, Integer version);
}
