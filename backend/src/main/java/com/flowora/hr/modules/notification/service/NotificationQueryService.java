package com.flowora.hr.modules.notification.service;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationQueryService {
    long unreadCount(Long userId);
    List<NotificationSummary> recent(Long userId, int limit);

    record NotificationSummary(Long id, String title, String businessType, Long businessId, String linkUrl,
                               String priority, LocalDateTime createdAt) {}
}
