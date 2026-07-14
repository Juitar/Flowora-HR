package com.flowora.hr.modules.salary.dto;

import java.util.List;

public record SalaryBatchDetailsView(SalaryBatchView batch, List<SalaryDetailView> details,
                                     List<SalaryCalculationAttemptView> attempts) {
}
