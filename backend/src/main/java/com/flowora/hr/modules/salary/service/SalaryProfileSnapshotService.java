package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.entity.SalaryProfileSnapshot;
import com.flowora.hr.modules.salary.integration.EmployeeSalaryProfileSource;

import java.time.YearMonth;
import java.util.List;

public interface SalaryProfileSnapshotService {
    List<SalaryProfileSnapshot> build(Long batchId, List<Long> employeeIds, YearMonth salaryMonth,
                                      List<EmployeeSalaryProfileSource> sources);

    List<SalaryProfileSnapshot> replace(Long batchId, List<Long> employeeIds, YearMonth salaryMonth,
                                        List<EmployeeSalaryProfileSource> sources);
}
