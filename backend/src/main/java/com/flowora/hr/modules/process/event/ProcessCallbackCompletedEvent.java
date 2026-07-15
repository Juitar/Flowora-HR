package com.flowora.hr.modules.process.event;

import java.time.LocalDateTime;

/** Standard completion envelope consumed by attendance and salary modules. */
public record ProcessCallbackCompletedEvent(
        String eventId,
        int schemaVersion,
        String producer,
        Long processInstanceId,
        String processType,
        String businessModule,
        Long businessId,
        String businessCode,
        String result,
        String callbackKey,
        String reason,
        LocalDateTime occurredAt
) {
}
