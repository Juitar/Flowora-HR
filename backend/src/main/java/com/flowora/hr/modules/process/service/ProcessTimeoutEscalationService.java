package com.flowora.hr.modules.process.service;

import java.time.LocalDateTime;

public interface ProcessTimeoutEscalationService {
    boolean escalateDueTask(Long taskId, LocalDateTime escalatedAt);
}
