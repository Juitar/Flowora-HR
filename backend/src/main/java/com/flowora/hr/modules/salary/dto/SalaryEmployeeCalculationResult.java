package com.flowora.hr.modules.salary.dto;

import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryDetail;
import com.flowora.hr.modules.salary.entity.TaxAccumulation;

import java.util.List;

public record SalaryEmployeeCalculationResult(
        List<SalaryDetail> details,
        Payslip payslip,
        TaxAccumulation taxAccumulation,
        boolean anomaly,
        String anomalyMessage
) {
}
