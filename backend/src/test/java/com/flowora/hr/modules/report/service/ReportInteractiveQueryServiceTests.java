package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.ReportExportPayload;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.service.impl.ReportInteractiveQueryServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReportInteractiveQueryServiceTests {
    @Test
    void convertsIdentifierColumnsToStringsBeforeReturningBrowserTable() {
        long id = 9_007_199_254_740_993L;
        ReportExportDataProvider provider = new ReportExportDataProvider() {
            @Override public boolean supports(String reportType) { return "TEST".equals(reportType); }
            @Override public ReportExportPayload load(ReportExportTask task, Map<String, Object> queryParams) {
                return new ReportExportPayload("test.xlsx", "test", List.of("员工ID", "姓名"),
                        List.of(List.of(id, "测试员工")), List.of());
            }
        };

        var response = new ReportInteractiveQueryServiceImpl(List.of(provider))
                .query("TEST", Map.of(), 1L, 1, 20);

        assertEquals(Long.toString(id), response.data().page().getRecords().getFirst().getFirst());
    }

    @Test
    void marksSalaryAmountColumnsAsSensitive() {
        ReportExportDataProvider provider = new ReportExportDataProvider() {
            @Override public boolean supports(String reportType) { return "SALARY_DETAIL".equals(reportType); }
            @Override public ReportExportPayload load(ReportExportTask task, Map<String, Object> queryParams) {
                return new ReportExportPayload("salary.xlsx", "salary", List.of("员工", "金额"),
                        List.of(List.of("测试员工", 1000)), List.of());
            }
        };

        var response = new ReportInteractiveQueryServiceImpl(List.of(provider))
                .query("SALARY_DETAIL", Map.of(), 1L, 1, 20);

        assertEquals(List.of(11), response.data().sensitiveColumns());
    }
}
