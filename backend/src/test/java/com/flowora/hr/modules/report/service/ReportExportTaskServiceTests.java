package com.flowora.hr.modules.report.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.report.dto.CreateReportExportCommand;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.mapper.ReportExportTaskMapper;
import com.flowora.hr.modules.report.service.impl.ReportExportTaskServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportExportTaskServiceTests {
    private final ReportExportTaskMapper mapper = mock(ReportExportTaskMapper.class);
    private final ReportExportPolicy policy = new ReportExportPolicy();
    private final ReportExportTaskService service = new ReportExportTaskServiceImpl(
            mapper, policy, new ObjectMapper());

    @Test
    void createsTaskWithRequestIdAndReturnsPersistedTask() {
        ReportExportTask stored = task(1L, "req-1", "{\"month\":\"2026-07\"}");
        when(mapper.selectOne(any())).thenReturn(null, stored);

        ReportExportTask result = service.create(command("req-1"));

        assertSame(stored, result);
        verify(mapper).insertIdempotent(any(ReportExportTask.class));
    }

    @Test
    void sameRequestReturnsExistingTaskWithoutCreatingAnother() {
        ReportExportTask existing = task(1L, "req-1", "{\"month\":\"2026-07\"}");
        when(mapper.selectOne(any())).thenReturn(existing);

        assertSame(existing, service.create(command("req-1")));

        verify(mapper, never()).insertIdempotent(any());
    }

    @Test
    void rejectsSameRequestIdWithDifferentPayload() {
        ReportExportTask existing = task(1L, "req-1", "{\"month\":\"2026-06\"}");
        when(mapper.selectOne(any())).thenReturn(existing);

        assertThrows(BusinessException.class, () -> service.create(command("req-1")));
    }

    @Test
    void appliesOneWayLifecycleAndSevenDayExpiry() {
        LocalDateTime now = LocalDateTime.of(2026, 7, 14, 18, 0);
        when(mapper.begin(1L, "PENDING", now)).thenReturn(1);
        when(mapper.complete(1L, 20L, now, now.plusDays(7))).thenReturn(1);

        service.begin(1L, now);
        service.complete(1L, 20L, now);

        verify(mapper).begin(1L, "PENDING", now);
        verify(mapper).complete(1L, 20L, now, now.plusDays(7));
    }

    @Test
    void dataQualityFailureIsPersistedWithoutPartialFile() {
        LocalDateTime now = LocalDateTime.of(2026, 7, 14, 18, 0);
        when(mapper.fail(1L, ReportExportPolicy.DATA_QUALITY_BLOCKED,
                "范围内存在关键数据异常", now)).thenReturn(1);

        service.fail(1L, ReportExportPolicy.DATA_QUALITY_BLOCKED,
                "范围内存在关键数据异常", now);

        verify(mapper).fail(1L, ReportExportPolicy.DATA_QUALITY_BLOCKED,
                "范围内存在关键数据异常", now);
    }

    private CreateReportExportCommand command(String requestId) {
        return new CreateReportExportCommand("ATTENDANCE_MONTHLY", 7L,
                requestId, Map.of("month", "2026-07"));
    }

    private ReportExportTask task(Long id, String requestId, String queryParams) {
        ReportExportTask task = new ReportExportTask();
        task.setId(id);
        task.setRequesterId(7L);
        task.setReportType("ATTENDANCE_MONTHLY");
        task.setRequestId(requestId);
        task.setQueryParams(queryParams);
        task.setStatus("PENDING");
        return task;
    }
}
