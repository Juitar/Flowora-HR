package com.flowora.hr.modules.attendance.event;

import java.time.LocalDateTime;

public record AttendanceApprovalCompletedEvent(
        String eventId,
        Long processInstanceId,
        String processType,
        String businessModule,
        Long businessId,
        String businessCode,
        String result,
        String callbackKey,
        LocalDateTime occurredAt
) {
}
