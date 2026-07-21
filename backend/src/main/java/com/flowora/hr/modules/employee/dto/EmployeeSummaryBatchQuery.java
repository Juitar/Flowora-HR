package com.flowora.hr.modules.employee.dto;

import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Set;

public record EmployeeSummaryBatchQuery(@NotEmpty Collection<Long> employeeIds,
                                        Set<String> fields,
                                        LocalDateTime effectiveTime) {
}
