package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.vo.ReportQualityResponse;
import com.flowora.hr.modules.report.vo.ReportTableData;

import java.util.Map;

public interface ReportInteractiveQueryService {
    ReportQualityResponse<ReportTableData> query(String reportType, Map<String, Object> params,
                                                 Long requesterId, long page, long size);
}
