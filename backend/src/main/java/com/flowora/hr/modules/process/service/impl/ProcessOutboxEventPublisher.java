package com.flowora.hr.modules.process.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.process.entity.ProcessOutboxEvent;
import com.flowora.hr.modules.process.event.ProcessTaskEscalatedEvent;
import com.flowora.hr.modules.process.event.ProcessTaskUrgedEvent;
import com.flowora.hr.modules.process.mapper.ProcessOutboxEventMapper;
import com.flowora.hr.modules.process.port.ProcessEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class ProcessOutboxEventPublisher implements ProcessEventPublisher {
    private static final String PENDING = "PENDING";
    private static final String PROCESS_TASK = "PROCESS_TASK";
    private static final String TASK_URGED = "PROCESS_TASK_URGED";
    private static final String TASK_ESCALATED = "PROCESS_TASK_ESCALATED";

    private final ProcessOutboxEventMapper outboxMapper;
    private final ObjectMapper objectMapper;

    public ProcessOutboxEventPublisher(ProcessOutboxEventMapper outboxMapper, ObjectMapper objectMapper) {
        this.outboxMapper = outboxMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishTaskUrged(ProcessTaskUrgedEvent event) {
        persist(event.eventId(), event.taskId(), TASK_URGED, event);
    }

    @Override
    public void publishTaskEscalated(ProcessTaskEscalatedEvent event) {
        persist(event.eventId(), event.taskId(), TASK_ESCALATED, event);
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
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("审批催办事件序列化失败", exception);
        }
    }
}
