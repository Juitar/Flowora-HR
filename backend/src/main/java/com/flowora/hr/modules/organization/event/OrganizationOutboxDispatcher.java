package com.flowora.hr.modules.organization.event;

import com.flowora.hr.modules.organization.entity.OrganizationEventOutbox;
import com.flowora.hr.modules.organization.mapper.OrganizationEventOutboxMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "organization.outbox", name = "publisher-enabled", havingValue = "true")
public class OrganizationOutboxDispatcher {
    private final OrganizationEventOutboxMapper outboxMapper;
    private final OrganizationEventPublisher eventPublisher;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(fixedDelayString = "${organization.outbox.fixed-delay-ms:5000}")
    public void dispatch() {
        for (OrganizationEventOutbox outbox : outboxMapper.selectDispatchable()) {
            try {
                eventPublisher.publish(new OrganizationChangedEvent(outbox.getEventId(), outbox.getEventType(),
                        outbox.getOrganizationVersion(), outbox.getPayload()));
                transactionTemplate.executeWithoutResult(status -> markPublished(outbox.getId()));
            } catch (RuntimeException exception) {
                transactionTemplate.executeWithoutResult(status -> markFailed(outbox.getId(), exception));
            }
        }
    }

    private void markPublished(Long id) {
        OrganizationEventOutbox current = outboxMapper.selectById(id);
        if (current == null || "PUBLISHED".equals(current.getStatus())) return;
        current.setStatus("PUBLISHED");
        current.setPublishedTime(LocalDateTime.now());
        current.setNextRetryTime(null);
        current.setLastError(null);
        outboxMapper.updateById(current);
    }

    private void markFailed(Long id, RuntimeException exception) {
        OrganizationEventOutbox current = outboxMapper.selectById(id);
        if (current == null || "PUBLISHED".equals(current.getStatus())) return;
        int retryCount = current.getRetryCount() + 1;
        long backoffSeconds = Math.min(3600L, 1L << Math.min(retryCount, 12));
        current.setStatus("FAILED");
        current.setRetryCount(retryCount);
        current.setNextRetryTime(LocalDateTime.now().plusSeconds(backoffSeconds));
        String message = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
        current.setLastError(message.substring(0, Math.min(message.length(), 512)));
        outboxMapper.updateById(current);
    }
}
