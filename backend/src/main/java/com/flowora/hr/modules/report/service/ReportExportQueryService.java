package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.vo.ReportExportTaskView;

public interface ReportExportQueryService {
    ReportExportTaskView get(Long taskId);

    boolean isOwnedBy(Long taskId, Long requesterId);
}
