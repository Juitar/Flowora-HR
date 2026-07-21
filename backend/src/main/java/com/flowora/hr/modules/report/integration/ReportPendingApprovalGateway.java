package com.flowora.hr.modules.report.integration;

/** 审批中心个人待办统计 Application Service 的报表消费侧适配端口。 */
public interface ReportPendingApprovalGateway {
    int countPending(Long requesterId, String requestId);
}
