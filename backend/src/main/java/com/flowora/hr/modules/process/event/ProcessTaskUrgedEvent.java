package com.flowora.hr.modules.process.event;

import java.time.LocalDateTime;

public record ProcessTaskUrgedEvent(
        String eventId,
        Long instanceId,
        Long taskId,
        String processType,
        String businessKey,
        String title,
        Long applicantUserId,
        String applicantName,
        Long assigneeUserId,
        LocalDateTime urgedAt,
        long urgeCount
) {
}
