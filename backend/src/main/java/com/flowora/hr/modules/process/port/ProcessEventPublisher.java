package com.flowora.hr.modules.process.port;

import com.flowora.hr.modules.process.event.ProcessTaskEscalatedEvent;
import com.flowora.hr.modules.process.event.ProcessTaskUrgedEvent;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;

/**
 * Persists approval-domain events without depending on notification internals.
 * A later delivery adapter may consume the process outbox and call the exported
 * notification application service.
 */
public interface ProcessEventPublisher {
    void publishTaskUrged(ProcessTaskUrgedEvent event);

    void publishTaskEscalated(ProcessTaskEscalatedEvent event);

    void publishCompletion(ProcessCallbackCompletedEvent event);
}
