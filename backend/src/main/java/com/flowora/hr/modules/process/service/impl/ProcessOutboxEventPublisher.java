package com.flowora.hr.modules.process.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import com.flowora.hr.modules.process.entity.ProcessOutboxEvent;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import com.flowora.hr.modules.process.event.ProcessTaskEscalatedEvent;
import com.flowora.hr.modules.process.event.ProcessTaskUrgedEvent;
import com.flowora.hr.modules.process.mapper.ProcessCallbackEventMapper;
import com.flowora.hr.modules.process.mapper.ProcessOutboxEventMapper;
import com.flowora.hr.modules.process.port.ProcessEventPublisher;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Service
public class ProcessOutboxEventPublisher implements ProcessEventPublisher {
    private static final String PENDING = "PENDING";
    private static final String PROCESS_TASK = "PROCESS_TASK";
    private static final String TASK_URGED = "PROCESS_URGE";
    private static final String TASK_ESCALATED = "PROCESS_ESCALATED";

    private final ProcessOutboxEventMapper outboxMapper;
    private final ProcessCallbackEventMapper callbackEventMapper;
    private final ObjectMapper objectMapper;

    public ProcessOutboxEventPublisher(ProcessOutboxEventMapper outboxMapper,
                                       ProcessCallbackEventMapper callbackEventMapper,
                                       ObjectMapper objectMapper) {
        this.outboxMapper = outboxMapper;
        this.callbackEventMapper = callbackEventMapper;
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
        callback.setPayloadHash(sha256(payload));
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
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("审批催办事件序列化失败", exception);
        }
    }

    private String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte item : hash) hex.append(String.format("%02x", item));
            return hex.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("缺少 SHA-256 算法", exception);
        }
    }
}
