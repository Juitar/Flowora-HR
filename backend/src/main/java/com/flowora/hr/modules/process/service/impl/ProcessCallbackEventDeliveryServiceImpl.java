package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import com.flowora.hr.modules.process.integration.ProcessCallbackEventDispatcher;
import com.flowora.hr.modules.process.mapper.ProcessCallbackEventMapper;
import com.flowora.hr.modules.process.service.ProcessCallbackEventDeliveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Service
public class ProcessCallbackEventDeliveryServiceImpl implements ProcessCallbackEventDeliveryService {
    private static final Logger log = LoggerFactory.getLogger(ProcessCallbackEventDeliveryServiceImpl.class);
    private static final long[] RETRY_DELAYS_MINUTES = {1, 5, 30};

    private final ProcessCallbackEventMapper mapper;
    private final ProcessCallbackEventDispatcher dispatcher;
    private final int batchSize;
    private final long leaseSeconds;
    private final Clock clock;

    @Autowired
    public ProcessCallbackEventDeliveryServiceImpl(
            ProcessCallbackEventMapper mapper,
            ProcessCallbackEventDispatcher dispatcher,
            @Value("${process.callback.delivery.batch-size:100}") int batchSize,
            @Value("${process.callback.delivery.lease-seconds:120}") long leaseSeconds) {
        this(mapper, dispatcher, batchSize, leaseSeconds, Clock.systemDefaultZone());
    }

    ProcessCallbackEventDeliveryServiceImpl(ProcessCallbackEventMapper mapper,
                                            ProcessCallbackEventDispatcher dispatcher,
                                            int batchSize,
                                            long leaseSeconds,
                                            Clock clock) {
        this.mapper = mapper;
        this.dispatcher = dispatcher;
        this.batchSize = Math.min(1000, Math.max(1, batchSize));
        this.leaseSeconds = Math.max(10, leaseSeconds);
        this.clock = clock;
    }

    @Override
    public int deliverDueEvents(LocalDateTime deliveredAt) {
        int consumed = 0;
        for (Long id : mapper.selectDeliverableIds(deliveredAt, batchSize)) {
            try {
                if (deliver(id, deliveredAt)) consumed++;
            } catch (RuntimeException exception) {
                log.error("审批完成事件单条投递异常，id={}，errorType={}",
                        id, exception.getClass().getSimpleName());
            }
        }
        return consumed;
    }

    private boolean deliver(Long id, LocalDateTime deliveredAt) {
        if (mapper.claim(id, deliveredAt, deliveredAt.plusSeconds(leaseSeconds)) != 1) return false;
        ProcessCallbackEvent event = mapper.selectById(id);
        if (event == null) return false;

        try {
            verifyPayload(event);
            dispatcher.dispatch(event.getPayloadJson());
            ProcessCallbackEvent acknowledged = mapper.selectById(id);
            if (acknowledged == null || !"SUCCESS".equals(acknowledged.getDeliveryStatus())) {
                throw new IllegalStateException("审批完成事件消费方未提交成功回执");
            }
            return true;
        } catch (RuntimeException exception) {
            recordFailure(event, exception, LocalDateTime.now(clock));
            return false;
        }
    }

    private void verifyPayload(ProcessCallbackEvent event) {
        if (event.getPayloadJson() == null || event.getPayloadHash() == null
                || !event.getPayloadHash().equals(sha256(event.getPayloadJson()))) {
            throw new IllegalStateException("审批完成事件载荷哈希校验失败");
        }
    }

    private void recordFailure(ProcessCallbackEvent event, RuntimeException exception, LocalDateTime failedAt) {
        int retryCount = event.getRetryCount() + 1;
        boolean dead = retryCount > RETRY_DELAYS_MINUTES.length;
        LocalDateTime nextRetryTime = dead ? null
                : failedAt.plusMinutes(RETRY_DELAYS_MINUTES[retryCount - 1]);
        mapper.recordDeliveryFailure(event.getId(), dead ? "DEAD" : "RETRYING", retryCount,
                nextRetryTime, limit(exception.getClass().getSimpleName(), 64),
                "审批完成事件投递失败", failedAt);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("缺少 SHA-256 算法", exception);
        }
    }

    private String limit(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
