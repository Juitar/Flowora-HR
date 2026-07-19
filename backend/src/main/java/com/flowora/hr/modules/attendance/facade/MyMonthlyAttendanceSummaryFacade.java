package com.flowora.hr.modules.attendance.facade;

import java.time.YearMonth;

/**
 * Public self-only monthly-summary contract for other modules in the modular monolith.
 * A {@code null} result means that the current account has no bound employee or no report for the month.
 */
public interface MyMonthlyAttendanceSummaryFacade {
    MyMonthlyAttendanceSummary queryMyMonthlySummary(YearMonth month);
}
