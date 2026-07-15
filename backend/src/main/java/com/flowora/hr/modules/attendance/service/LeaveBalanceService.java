package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.AnnualLeaveGrantResult;

import java.math.BigDecimal;
import java.time.YearMonth;

public interface LeaveBalanceService {
    void freeze(Long employeeId, String leaveType, int year, BigDecimal hours);
    void approveFrozen(Long employeeId, String leaveType, int year, BigDecimal hours);
    void releaseFrozen(Long employeeId, String leaveType, int year, BigDecimal hours);
    void grantCompTime(Long employeeId, Long overtimeRequestId, BigDecimal hours, YearMonth overtimeMonth);
    AnnualLeaveGrantResult grantAnnual(Long employeeId, Long sourceId, int year, int tenureYears,
                                       int activeMonthsInYear);
}
