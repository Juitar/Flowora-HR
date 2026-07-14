package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.CreateReportExportCommand;
import com.flowora.hr.modules.report.entity.ReportExportTask;

import java.time.LocalDateTime;

public interface ReportExportTaskService {
    ReportExportTask create(CreateReportExportCommand command);

    void begin(Long taskId, LocalDateTime startTime);

    void complete(Long taskId, Long fileId, LocalDateTime finishTime);

    void fail(Long taskId, String errorCode, String errorMessage, LocalDateTime finishTime);

    void retry(Long taskId, LocalDateTime startTime);

    void expire(Long taskId, LocalDateTime now);
}
