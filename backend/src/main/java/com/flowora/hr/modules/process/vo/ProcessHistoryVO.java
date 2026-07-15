package com.flowora.hr.modules.process.vo;

import java.time.LocalDateTime;

public record ProcessHistoryVO(
        String historyId, String taskId, String action, String operatorName,
        String comment, String fromStatus, String toStatus, LocalDateTime operatedAt
) {
}
