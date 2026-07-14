package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.report.dto.DataQualityViolation;
import com.flowora.hr.modules.report.entity.ReportDataQualityIssue;
import com.flowora.hr.modules.report.mapper.ReportDataQualityIssueMapper;
import com.flowora.hr.modules.report.service.impl.ReportDataQualityIssueServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportDataQualityIssueServiceTests {
    private final ReportDataQualityIssueMapper mapper = mock(ReportDataQualityIssueMapper.class);
    private final ReportDataQualityIssueService service = new ReportDataQualityIssueServiceImpl(mapper);

    @Test
    void upsertsCurrentRulesAndResolvesRulesThatDisappeared() {
        ReportDataQualityIssue old = new ReportDataQualityIssue();
        old.setId(1L);
        old.setRuleCode("NEGATIVE_VALUE");
        old.setStatus("OPEN");
        when(mapper.selectList(any())).thenReturn(List.of(old));
        LocalDateTime now = LocalDateTime.of(2026, 7, 14, 18, 0);
        var current = new DataQualityViolation("ATTENDANCE", "ATT_MONTHLY_SUMMARY", 9L,
                3L, "SOURCE_STATUS_INVALID", "ERROR", "考勤月报状态不符合统计口径");

        service.synchronizeSource("2026-07", "ATTENDANCE", "ATT_MONTHLY_SUMMARY", 9L,
                List.of(current), now, 7L);

        verify(mapper).upsertOpen(any(ReportDataQualityIssue.class));
        verify(mapper).updateById(old);
        assertEquals("RESOLVED", old.getStatus());
        assertEquals(now, old.getResolvedTime());
    }

    @Test
    void rejectsViolationFromAnotherSourceInsteadOfClosingWrongScope() {
        var wrong = new DataQualityViolation("SALARY", "SALARY_BATCH", 10L,
                3L, "SOURCE_STATUS_INVALID", "ERROR", "状态错误");

        assertThrows(BusinessException.class, () -> service.synchronizeSource(
                "2026-07", "ATTENDANCE", "ATT_MONTHLY_SUMMARY", 9L,
                List.of(wrong), LocalDateTime.now(), 7L));

        verify(mapper, never()).upsertOpen(any());
    }

    @Test
    void requiresReasonWhenAuthorizedCallerIgnoresOpenIssue() {
        ReportDataQualityIssue issue = new ReportDataQualityIssue();
        issue.setId(1L);
        issue.setStatus("OPEN");
        when(mapper.selectById(1L)).thenReturn(issue);
        when(mapper.updateById(issue)).thenReturn(1);
        LocalDateTime now = LocalDateTime.of(2026, 7, 14, 18, 0);

        service.ignore(1L, "经核实为允许的历史差异", 7L, now);

        assertEquals("IGNORED", issue.getStatus());
        assertEquals("经核实为允许的历史差异", issue.getIgnoreReason());
        assertEquals(7L, issue.getResolverId());
        assertThrows(BusinessException.class, () -> service.ignore(1L, "", 7L, now));
    }
}
