package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.entity.ReportDataQualityIssue;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.mapper.ReportDataQualityIssueMapper;
import com.flowora.hr.modules.report.mapper.ReportExportTaskMapper;
import com.flowora.hr.modules.report.service.impl.ReportDataQualityQueryServiceImpl;
import com.flowora.hr.modules.report.service.impl.ReportExportQueryServiceImpl;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportOwnershipQueryServiceTests {
    @Test
    void exportOwnershipUsesRequesterId() {
        ReportExportTaskMapper tasks = mock(ReportExportTaskMapper.class);
        ReportExportTask task = new ReportExportTask();
        task.setRequesterId(10L);
        when(tasks.selectById(700L)).thenReturn(task);

        ReportExportQueryService service = new ReportExportQueryServiceImpl(tasks);

        assertThat(service.isOwnedBy(700L, 10L)).isTrue();
        assertThat(service.isOwnedBy(700L, 11L)).isFalse();
    }

    @Test
    void qualityScopeMapsEmployeeScopedSourcesOnly() {
        ReportDataQualityIssueMapper issues = mock(ReportDataQualityIssueMapper.class);
        ReportDataQualityIssue issue = new ReportDataQualityIssue();
        issue.setDataDomain("ATTENDANCE");
        issue.setSourceType("ATT_MONTHLY_SUMMARY_MISSING");
        issue.setSourceId(100L);
        issue.setDepartmentId(20L);
        when(issues.selectById(800L)).thenReturn(issue);

        var scope = new ReportDataQualityQueryServiceImpl(issues).scope(800L).orElseThrow();

        assertThat(scope.dataDomain()).isEqualTo("ATTENDANCE");
        assertThat(scope.employeeId()).isEqualTo(100L);
        assertThat(scope.departmentId()).isEqualTo(20L);
    }
}
