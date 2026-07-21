package com.flowora.hr.modules.report.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDateTime;

public record ReportExportTaskView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                   String reportType, String status,
                                   @JsonSerialize(using = ToStringSerializer.class) Long fileId,
                                   String errorCode, String errorMessage, LocalDateTime startTime,
                                   LocalDateTime finishTime, LocalDateTime expireTime,
                                   LocalDateTime createTime) {
}
