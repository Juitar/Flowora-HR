package com.flowora.hr.modules.process.scheduler;

import com.flowora.hr.modules.process.service.ProcessCallbackEventDeliveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@ConditionalOnProperty(prefix = "process.callback.delivery", name = "enabled",
        havingValue = "true", matchIfMissing = true)
public class ProcessCallbackEventDeliveryScheduler {
    private static final Logger log = LoggerFactory.getLogger(ProcessCallbackEventDeliveryScheduler.class);
    private final ProcessCallbackEventDeliveryService deliveryService;

    public ProcessCallbackEventDeliveryScheduler(ProcessCallbackEventDeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @Scheduled(initialDelayString = "${process.callback.delivery.initial-delay-ms:30000}",
            fixedDelayString = "${process.callback.delivery.scan-interval-ms:30000}")
    public void deliver() {
        int consumed = deliveryService.deliverDueEvents(LocalDateTime.now());
        if (consumed > 0) log.info("审批完成事件投递完成，成功事件数={}", consumed);
    }
}
