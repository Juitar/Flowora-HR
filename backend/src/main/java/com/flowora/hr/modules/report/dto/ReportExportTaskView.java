package com.flowora.hr.modules.report.dto;

import java.time.LocalDateTime;

public record ReportExportTaskView(Long id, String reportType, String status, Long fileId,
                                   String errorCode, String errorMessage, LocalDateTime startTime,
                                   LocalDateTime finishTime, LocalDateTime expireTime,
                                   LocalDateTime createTime) {
}
