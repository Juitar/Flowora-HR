package com.flowora.hr.modules.process.vo;

import java.time.LocalDateTime;

public record ProcessOutboxEventVO(
        String id,
        String eventId,
        String aggregateType,
        String aggregateId,
        String eventType,
        String status,
        int retryCount,
        LocalDateTime nextRetryTime,
        LocalDateTime publishedAt,
        String errorType,
        int manualRetryCount,
        String lastManualRetryBy,
        LocalDateTime lastManualRetryAt,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
}
