package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.MyMonthlyAttendanceSummary;

import java.time.YearMonth;
import java.util.Optional;

/**
 * Public attendance-module boundary for employee self-service consumers.
 * The current authenticated employee is resolved inside the attendance module;
 * callers must never provide an employee id.
 */
public interface AttendanceSelfServiceFacade {
    Optional<MyMonthlyAttendanceSummary> queryMyMonthlySummary(YearMonth month);
}
