package com.flowora.hr.modules.attendance.service;

import java.time.LocalDate;

public interface AttendanceSummaryRecalculationService {
    void recalculateOrPend(String eventId, String businessType, Long businessId, Long employeeId,
                           LocalDate startDate, LocalDate endDate);

    void processPending(Long employeeId, String summaryMonth);
}
