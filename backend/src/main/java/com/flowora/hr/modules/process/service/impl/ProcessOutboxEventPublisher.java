package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import com.flowora.hr.modules.process.entity.ProcessOutboxEvent;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import com.flowora.hr.modules.process.event.ProcessTaskEscalatedEvent;
import com.flowora.hr.modules.process.event.ProcessTaskUrgedEvent;
import com.flowora.hr.modules.process.mapper.ProcessCallbackEventMapper;
import com.flowora.hr.modules.process.mapper.ProcessOutboxEventMapper;
import com.flowora.hr.modules.process.port.ProcessEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class ProcessOutboxEventPublisher implements ProcessEventPublisher {
    private static final String PENDING = "PENDING";
    private static final String PROCESS_TASK = "PROCESS_TASK";
    private static final String TASK_URGED = "PROCESS_URGE";
    private static final String TASK_ESCALATED = "PROCESS_ESCALATED";

    private final ProcessOutboxEventMapper outboxMapper;
    private final ProcessCallbackEventMapper callbackEventMapper;
    private final ProcessCallbackPayloadIntegrity payloadIntegrity;

    public ProcessOutboxEventPublisher(ProcessOutboxEventMapper outboxMapper,
                                       ProcessCallbackEventMapper callbackEventMapper,
                                       ProcessCallbackPayloadIntegrity payloadIntegrity) {
        this.outboxMapper = outboxMapper;
        this.callbackEventMapper = callbackEventMapper;
        this.payloadIntegrity = payloadIntegrity;
    }

    @Override
    public void publishTaskUrged(ProcessTaskUrgedEvent event) {
        persist(event.eventId(), event.taskId(), TASK_URGED, event);
    }

    @Override
    public void publishTaskEscalated(ProcessTaskEscalatedEvent event) {
        persist(event.eventId(), event.taskId(), TASK_ESCALATED, event);
    }

    @Override
    public void publishCompletion(ProcessCallbackCompletedEvent event) {
        String payload = payload(event);
        ProcessCallbackEvent callback = new ProcessCallbackEvent();
        callback.setEventId(event.eventId());
        callback.setInstanceId(event.processInstanceId());
        callback.setBusinessModule(event.businessModule());
        callback.setBusinessId(event.businessId());
        callback.setResult(event.result());
        callback.setCallbackKey(event.callbackKey());
        callback.setPayloadJson(payload);
        callback.setPayloadHash(payloadIntegrity.hash(payload));
        callback.setDeliveryStatus(PENDING);
        callback.setRetryCount(0);
        callbackEventMapper.insert(callback);
    }

    private void persist(String eventId, Long taskId, String eventType, Object payload) {
        ProcessOutboxEvent outbox = new ProcessOutboxEvent();
        outbox.setEventId(eventId);
        outbox.setAggregateType(PROCESS_TASK);
        outbox.setAggregateId(taskId);
        outbox.setEventType(eventType);
        outbox.setPayloadJson(payload(payload));
        outbox.setStatus(PENDING);
        outbox.setRetryCount(0);
        outboxMapper.insert(outbox);
    }

    private String payload(Object event) {
        return payloadIntegrity.serialize(event);
    }
}
