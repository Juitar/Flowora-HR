package com.flowora.hr.modules.process.service;

import java.time.LocalDateTime;

public interface ProcessCallbackEventDeliveryService {
    int deliverDueEvents(LocalDateTime deliveredAt);
}
