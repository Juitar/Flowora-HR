package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.dto.SalaryPayslipView;

public interface SalaryPayslipService {
    SalaryPayslipView viewMine(Long payslipId, Long employeeId, Long userId, String secondFactorTicket);
}
