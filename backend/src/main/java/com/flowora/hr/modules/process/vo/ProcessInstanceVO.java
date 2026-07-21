package com.flowora.hr.modules.process.vo;

import java.time.LocalDateTime;
import java.util.List;

public record ProcessInstanceVO(
        String instanceId, String title, String processType, String businessKey,
        String status, int version, LocalDateTime submittedAt, LocalDateTime completedAt,
        List<String> allowedActions
) {
}
