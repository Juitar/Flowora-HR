package com.flowora.hr.modules.report.service.impl;

import com.flowora.hr.modules.report.dto.DataQualityViolation;
import com.flowora.hr.modules.report.dto.DataQualitySubject;
import com.flowora.hr.modules.report.vo.HrDashboardData;
import com.flowora.hr.modules.report.dto.ReportExportPayload;
import com.flowora.hr.modules.report.vo.ReportQualityResponse;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.service.ReportDashboardService;
import com.flowora.hr.modules.report.service.ReportExportDataProvider;
import com.flowora.hr.modules.report.service.ReportQueryParameterParser;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class HrOverviewExportDataProvider implements ReportExportDataProvider {
    private final ReportDashboardService dashboardService;
    private final ReportQueryParameterParser parser;

    public HrOverviewExportDataProvider(ReportDashboardService dashboardService,
                                        ReportQueryParameterParser parser) {
        this.dashboardService = dashboardService;
        this.parser = parser;
    }

    @Override
    public boolean supports(String reportType) {
        return "HR_OVERVIEW".equals(reportType);
    }

    @Override
    public ReportExportPayload load(ReportExportTask task, Map<String, Object> queryParams) {
        String month = parser.month(queryParams);
        ReportQualityResponse<HrDashboardData> response = dashboardService.hr(month,
                parser.employeeIds(queryParams), parser.departmentIds(queryParams), task.getRequesterId());
        List<DataQualityViolation> violations = new ArrayList<>();
        List<List<?>> rows = new ArrayList<>();
        if (!"VALID".equals(response.dataQualityStatus()) || response.data() == null) {
            violations.add(new DataQualityViolation("REPORT", "HR_OVERVIEW", null, null,
                    "TRUSTED_SNAPSHOT_MISSING", "ERROR", "HR 概览缺少完整可信快照"));
        } else {
            response.data().metrics().forEach((code, value) -> rows.add(List.of(month, code, value)));
        }
        return new ReportExportPayload("HR概览-" + month + ".xlsx", "HR概览",
                List.of("月份", "指标编码", "指标值"), rows, violations,
                List.of(new DataQualitySubject("REPORT", "HR_OVERVIEW", null)));
    }
}
