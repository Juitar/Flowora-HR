package com.flowora.hr.modules.employee.vo;

import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import java.util.List;

public record EmployeeSummaryBatchResult(List<EmployeeSummary> records,
                                         List<Long> missingEmployeeIds,
                                         String dataVersion) {
}
