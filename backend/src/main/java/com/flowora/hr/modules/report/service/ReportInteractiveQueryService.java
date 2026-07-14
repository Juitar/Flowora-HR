package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.ReportQualityResponse;
import com.flowora.hr.modules.report.dto.ReportTableData;

import java.util.Map;

public interface ReportInteractiveQueryService {
    ReportQualityResponse<ReportTableData> query(String reportType, Map<String, Object> params,
                                                 Long requesterId, long page, long size);
}
