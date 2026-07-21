package com.flowora.hr.modules.process.vo;

import java.time.LocalDateTime;
import java.util.List;

public record ProcessTaskVO(
        String taskId, String instanceId, String nodeKey, String nodeName, String title, String processType,
        String applicantSummary, LocalDateTime submittedAt, LocalDateTime dueTime,
        String status, int version, List<String> allowedActions, UrgePolicyVO urgePolicy
) {
}
