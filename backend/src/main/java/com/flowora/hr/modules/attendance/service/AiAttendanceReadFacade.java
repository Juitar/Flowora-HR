package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.vo.MonthlySummaryView;
import java.util.List;

/** Scope-enforcing read facade for cross-module assistants. */
public interface AiAttendanceReadFacade {
    MonthlySummaryView mySummary(String month);
    MonthlySummaryView employeeSummary(Long employeeId, String month);
    List<MonthlySummaryView> anomalies(String month, int size);
    List<?> leaveBalance(Integer year);
}
