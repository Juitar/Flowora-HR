package com.flowora.hr.modules.process.port;

import com.flowora.hr.modules.process.event.ProcessOutboxMessage;

import java.util.Set;

/**
 * Exported delivery port for notification or other non-core adapters.
 * Consumers must be idempotent by eventId because delivery is at-least-once.
 */
public interface ProcessOutboxConsumer {
    Set<String> supportedEventTypes();

    void consume(ProcessOutboxMessage message) throws Exception;
}
