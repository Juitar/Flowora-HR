package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.ReportExportPayload;
import com.flowora.hr.modules.report.entity.ReportExportTask;

import java.util.Map;

public interface ReportExportDataProvider {
    boolean supports(String reportType);

    ReportExportPayload load(ReportExportTask task, Map<String, Object> queryParams);
}
