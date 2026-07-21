package com.flowora.hr.modules.report.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.report.integration.ReportCurrentUserGateway;
import com.flowora.hr.modules.report.service.AiReportReadFacade;
import com.flowora.hr.modules.report.service.ReportDashboardService;
import com.flowora.hr.modules.report.service.ReportExportQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import java.time.YearMonth;
import java.util.List;

@Service @RequiredArgsConstructor
public class AiReportReadFacadeImpl implements AiReportReadFacade {
    private final ReportDashboardService dashboards; private final ReportExportQueryService exports; private final ObjectProvider<ReportCurrentUserGateway> currentUsers;
    @Override public Object metricSummary(String month) { ReportCurrentUserGateway user = current(); return dashboards.decision(validMonth(month), user.resolveEmployeeScope("report:decision:view", List.of()), user.resolveDepartmentScope("report:decision:view", List.of()), user.currentUserId()); }
    @Override public Object trendSummary(String month) { return metricSummary(month); }
    @Override public Object exportStatus(Long taskId) { if (taskId == null || taskId <= 0 || !current().canAccessExportTask(taskId)) throw new BusinessException(2_12_001, "无权访问报表导出任务"); return exports.get(taskId); }
    private ReportCurrentUserGateway current() { ReportCurrentUserGateway gateway = currentUsers.getIfAvailable(); if (gateway == null) throw new BusinessException(2_01_001, "当前用户上下文尚未装配"); return gateway; }
    private String validMonth(String month) { return YearMonth.parse(month).toString(); }
}
