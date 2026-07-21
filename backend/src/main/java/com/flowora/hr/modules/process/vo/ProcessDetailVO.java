package com.flowora.hr.modules.process.vo;

import java.time.LocalDateTime;
import java.util.List;

public record ProcessDetailVO(
        String instanceId, String processType, String businessKey, String title,
        String businessSummary, String applicantSummary, String status, int version,
        LocalDateTime submittedAt, LocalDateTime completedAt, ProcessTaskVO currentTask,
        ProcessCurrentApprovalVO currentApproval,
        List<ProcessHistoryVO> history, List<String> allowedActions
) {
}
