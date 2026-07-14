package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.ReportExportTaskView;

public interface ReportExportQueryService {
    ReportExportTaskView get(Long taskId);
}
