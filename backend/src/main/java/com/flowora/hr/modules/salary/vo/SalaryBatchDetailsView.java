package com.flowora.hr.modules.salary.vo;

import java.util.List;

public record SalaryBatchDetailsView(SalaryBatchView batch, List<SalaryDetailView> details,
                                     List<SalaryCalculationAttemptView> attempts,
                                     List<SalaryAdjustmentView> adjustments) {
}
