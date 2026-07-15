package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.salary.dto.SalaryEmployeeCalculationResult;
import com.flowora.hr.modules.salary.entity.SalaryAdjustment;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.entity.SalaryProfileSnapshot;
import com.flowora.hr.modules.salary.entity.TaxAccumulation;

import java.time.YearMonth;
import java.util.List;

public interface SalaryEmployeeCalculator {
    SalaryEmployeeCalculationResult calculate(Long batchId, YearMonth salaryMonth,
                                                SalaryProfileSnapshot profile,
                                                ConfirmedMonthlySummary attendance,
                                                List<SalaryItem> salaryItems,
                                                List<SalaryAdjustment> adjustments,
                                                TaxAccumulation priorAccumulation);
}
