package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.modules.process.entity.ProcessOutboxEvent;
import com.flowora.hr.modules.process.event.ProcessOutboxMessage;
import com.flowora.hr.modules.process.mapper.ProcessOutboxEventMapper;
import com.flowora.hr.modules.process.model.ProcessOutboxStatus;
import com.flowora.hr.modules.process.port.ProcessOutboxConsumer;
import com.flowora.hr.modules.process.service.ProcessOutboxConsumerRegistry;
import com.flowora.hr.modules.process.service.ProcessOutboxDeliveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.UUID;

@Service
public class ProcessOutboxDeliveryServiceImpl implements ProcessOutboxDeliveryService {
    private static final Logger log = LoggerFactory.getLogger(ProcessOutboxDeliveryServiceImpl.class);

    private final ProcessOutboxEventMapper outboxMapper;
    private final ProcessOutboxConsumerRegistry consumerRegistry;
    private final int batchSize;
    private final int maxAttempts;
    private final long baseRetrySeconds;
    private final long maxRetrySeconds;
    private final long leaseSeconds;
    private final Clock clock;

    @Autowired
    public ProcessOutboxDeliveryServiceImpl(
            ProcessOutboxEventMapper outboxMapper,
            ProcessOutboxConsumerRegistry consumerRegistry,
            @Value("${process.outbox.delivery.batch-size:100}") int batchSize,
            @Value("${process.outbox.delivery.max-attempts:8}") int maxAttempts,
            @Value("${process.outbox.delivery.base-retry-seconds:30}") long baseRetrySeconds,
            @Value("${process.outbox.delivery.max-retry-seconds:3600}") long maxRetrySeconds,
            @Value("${process.outbox.delivery.lease-seconds:120}") long leaseSeconds) {
        this(outboxMapper, consumerRegistry, batchSize, maxAttempts, baseRetrySeconds,
                maxRetrySeconds, leaseSeconds, Clock.systemDefaultZone());
    }

    ProcessOutboxDeliveryServiceImpl(
            ProcessOutboxEventMapper outboxMapper,
            ProcessOutboxConsumerRegistry consumerRegistry,
            int batchSize,
            int maxAttempts,
            long baseRetrySeconds,
            long maxRetrySeconds,
            long leaseSeconds,
            Clock clock) {
        this.outboxMapper = outboxMapper;
        this.consumerRegistry = consumerRegistry;
        this.batchSize = Math.min(1000, Math.max(1, batchSize));
        this.maxAttempts = Math.min(100, Math.max(1, maxAttempts));
        this.baseRetrySeconds = Math.max(1, baseRetrySeconds);
        this.maxRetrySeconds = Math.max(this.baseRetrySeconds, maxRetrySeconds);
        this.leaseSeconds = Math.max(10, leaseSeconds);
        this.clock = clock;
    }

    @Override
    public int deliverDueEvents(LocalDateTime deliveredAt) {
        if (consumerRegistry.supportedEventTypes().isEmpty()) return 0;
        int published = 0;
        var eventTypes = new ArrayList<>(consumerRegistry.supportedEventTypes());
        for (Long eventId : outboxMapper.selectDeliverableIds(eventTypes, deliveredAt, batchSize)) {
            try {
                if (deliver(eventId, deliveredAt)) published++;
            } catch (RuntimeException exception) {
                log.error("审批 Outbox 单条投递异常，id={}，errorType={}",
                        eventId, exception.getClass().getSimpleName());
            }
        }
        return published;
    }

    private boolean deliver(Long id, LocalDateTime deliveredAt) {
        ProcessOutboxEvent candidate = outboxMapper.selectById(id);
        if (candidate == null) return false;
        ProcessOutboxConsumer consumer = consumerRegistry.find(candidate.getEventType()).orElse(null);
        if (consumer == null) return false;

        String lockToken = UUID.randomUUID().toString();
        if (outboxMapper.claim(id, lockToken, deliveredAt, deliveredAt.plusSeconds(leaseSeconds)) != 1) {
            return false;
        }
        ProcessOutboxEvent claimed = outboxMapper.selectById(id);
        if (claimed == null || !ProcessOutboxStatus.PROCESSING.name().equals(claimed.getStatus())
                || !lockToken.equals(claimed.getLockToken())) {
            return false;
        }

        int attempt = claimed.getRetryCount() + 1;
        try {
            consumer.consume(message(claimed, attempt));
            return outboxMapper.acknowledge(id, lockToken, LocalDateTime.now(clock)) == 1;
        } catch (Exception exception) {
            recordFailure(claimed, lockToken, attempt, exception, LocalDateTime.now(clock));
            log.warn("审批 Outbox 投递失败，eventId={}，attempt={}，errorType={}",
                    claimed.getEventId(), attempt, exception.getClass().getSimpleName());
            return false;
        }
    }

    private ProcessOutboxMessage message(ProcessOutboxEvent event, int attempt) {
        return new ProcessOutboxMessage(event.getEventId(), event.getAggregateType(),
                event.getAggregateId().toString(), event.getEventType(), event.getPayloadJson(), attempt);
    }

    private void recordFailure(ProcessOutboxEvent event, String lockToken, int attempt,
                               Exception exception, LocalDateTime failedAt) {
        boolean dead = attempt >= maxAttempts;
        LocalDateTime nextRetryTime = dead ? null : failedAt.plusSeconds(retryDelay(attempt));
        outboxMapper.recordFailure(event.getId(), lockToken,
                dead ? ProcessOutboxStatus.DEAD.name() : ProcessOutboxStatus.FAILED.name(),
                attempt, nextRetryTime, exception.getClass().getSimpleName(), failedAt);
    }

    private long retryDelay(int attempt) {
        int shift = Math.min(30, Math.max(0, attempt - 1));
        long multiplier = 1L << shift;
        if (baseRetrySeconds > Long.MAX_VALUE / multiplier) return maxRetrySeconds;
        return Math.min(maxRetrySeconds, baseRetrySeconds * multiplier);
    }
}
