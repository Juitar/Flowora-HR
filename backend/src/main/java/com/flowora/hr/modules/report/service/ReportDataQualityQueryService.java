package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.report.dto.ReportDataQualityIssueView;

import java.util.List;

public interface ReportDataQualityQueryService {
    PageResult<ReportDataQualityIssueView> page(String month, String domain, String status,
                                                List<Long> departmentIds, long page, long size);
}
