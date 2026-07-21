package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.entity.DailySummary;

import java.time.LocalDate;

public interface AttendanceDailySummaryService {
    DailySummary recalculate(Long employeeId, LocalDate workDate);
}
