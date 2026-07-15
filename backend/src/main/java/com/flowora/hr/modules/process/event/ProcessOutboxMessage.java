package com.flowora.hr.modules.process.event;

public record ProcessOutboxMessage(
        String eventId,
        String aggregateType,
        String aggregateId,
        String eventType,
        String payloadJson,
        int attempt
) {
}
