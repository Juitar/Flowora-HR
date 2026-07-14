package com.flowora.hr.modules.notification.service;

import com.flowora.hr.modules.system.service.ManagedJob;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationRetryManagedJob implements ManagedJob {
    private final NotificationDeliveryService delivery;
    @Override public String code() { return "notification-email-retry"; }
    @Override public void execute() { delivery.retryPendingEmails(); }
}
