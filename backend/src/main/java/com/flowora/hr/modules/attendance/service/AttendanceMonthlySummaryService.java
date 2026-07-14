package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.entity.MonthlySummary;

public interface AttendanceMonthlySummaryService {
    MonthlySummary generate(Long employeeId, String summaryMonth);
}
