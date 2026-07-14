package com.flowora.hr.modules.report.integration;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public record ReportEmployeeDimensionQuery(List<Long> employeeIds, Set<String> fields,
                                           LocalDateTime effectiveTime, Long requesterId) {
}
