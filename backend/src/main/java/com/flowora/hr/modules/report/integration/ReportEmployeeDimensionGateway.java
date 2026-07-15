package com.flowora.hr.modules.report.integration;

import java.util.List;

/** 员工档案 EmployeeQueryService.batchSummary(...) 的报表消费侧适配端口。 */
public interface ReportEmployeeDimensionGateway {
    List<ReportEmployeeDimensionSource> query(ReportEmployeeDimensionQuery query);
}
