package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionSource;

import java.time.LocalDateTime;
import java.util.Set;

/** Shared report-month eligibility rule for dashboards, queries and exports. */
public final class ReportHistoricalEmployeePolicy {
    private static final Set<String> ACTIVE_STATUSES = Set.of("PROBATION", "REGULAR", "PENDING_LEAVE");

    private ReportHistoricalEmployeePolicy() {
    }

    public static boolean eligibleAt(ReportEmployeeDimensionSource source, LocalDateTime effectiveTime) {
        return source != null && source.employeeId() != null && source.entryDate() != null
                && effectiveTime != null && !source.entryDate().isAfter(effectiveTime.toLocalDate())
                && ACTIVE_STATUSES.contains(source.employmentStatus());
    }
}
