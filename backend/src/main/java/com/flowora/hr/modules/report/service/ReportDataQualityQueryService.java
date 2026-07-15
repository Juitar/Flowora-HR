package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.report.vo.ReportDataQualityIssueView;

import java.util.List;

public interface ReportDataQualityQueryService {
    PageResult<ReportDataQualityIssueView> page(String month, List<String> domains, String status,
                                                List<Long> employeeIds, List<Long> departmentIds,
                                                long page, long size);
}
