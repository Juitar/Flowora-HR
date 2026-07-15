package com.flowora.hr.modules.process.scheduler;

import com.flowora.hr.modules.process.service.ProcessOutboxDeliveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@ConditionalOnProperty(prefix = "process.outbox.delivery", name = "enabled",
        havingValue = "true", matchIfMissing = true)
public class ProcessOutboxDeliveryScheduler {
    private static final Logger log = LoggerFactory.getLogger(ProcessOutboxDeliveryScheduler.class);

    private final ProcessOutboxDeliveryService deliveryService;

    public ProcessOutboxDeliveryScheduler(ProcessOutboxDeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @Scheduled(initialDelayString = "${process.outbox.delivery.initial-delay-ms:30000}",
            fixedDelayString = "${process.outbox.delivery.scan-interval-ms:30000}")
    public void deliver() {
        deliverDueEvents(LocalDateTime.now());
    }

    int deliverDueEvents(LocalDateTime deliveredAt) {
        int published = deliveryService.deliverDueEvents(deliveredAt);
        if (published > 0) log.info("审批 Outbox 投递完成，成功事件数={}", published);
        return published;
    }
}
