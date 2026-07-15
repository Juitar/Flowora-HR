package com.flowora.hr.modules.process.event;

import java.time.LocalDateTime;

public record ProcessTaskEscalatedEvent(
        String eventId,
        Long instanceId,
        Long taskId,
        String processType,
        String businessKey,
        String title,
        Long applicantUserId,
        Long assigneeUserId,
        LocalDateTime dueTime,
        LocalDateTime escalatedAt
) {
}
