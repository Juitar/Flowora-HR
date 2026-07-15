package com.flowora.hr.modules.process.service;

import com.flowora.hr.modules.process.port.ProcessOutboxConsumer;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class ProcessOutboxConsumerRegistry {
    private final Map<String, ProcessOutboxConsumer> consumers;

    public ProcessOutboxConsumerRegistry(List<ProcessOutboxConsumer> consumers) {
        Map<String, ProcessOutboxConsumer> registered = new LinkedHashMap<>();
        for (ProcessOutboxConsumer consumer : consumers) {
            Set<String> eventTypes = consumer.supportedEventTypes();
            if (eventTypes == null || eventTypes.isEmpty()) {
                throw new IllegalStateException("审批 Outbox 消费者必须声明事件类型");
            }
            for (String eventType : eventTypes) {
                if (eventType == null || eventType.isBlank()) {
                    throw new IllegalStateException("审批 Outbox 事件类型不能为空");
                }
                ProcessOutboxConsumer previous = registered.putIfAbsent(eventType, consumer);
                if (previous != null) {
                    throw new IllegalStateException("审批 Outbox 事件类型存在重复消费者: " + eventType);
                }
            }
        }
        this.consumers = Collections.unmodifiableMap(registered);
    }

    public Set<String> supportedEventTypes() {
        return consumers.keySet();
    }

    public Optional<ProcessOutboxConsumer> find(String eventType) {
        return Optional.ofNullable(consumers.get(eventType));
    }
}
