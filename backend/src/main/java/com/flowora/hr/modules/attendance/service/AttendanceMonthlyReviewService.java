package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.entity.MonthlySummary;

public interface AttendanceMonthlyReviewService {
    MonthlySummary review(Long summaryId, String action, Long reviewerId);
}
