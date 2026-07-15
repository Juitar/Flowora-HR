package com.flowora.hr.modules.report.integration;

/**
 * 入转调离 DepartureStatisticsQueryService 的报表消费侧适配端口。
 * 只接收对方按正式完成状态、实际离职生效日期和离职时部门快照计算后的去重人数。
 */
public interface ReportDepartureStatisticsGateway {
    ReportDepartureStatisticsResult query(ReportDepartureStatisticsQuery query);
}
