package com.flowora.hr.modules.process.service;

import java.time.LocalDateTime;

public interface ProcessOutboxDeliveryService {
    int deliverDueEvents(LocalDateTime deliveredAt);
}
