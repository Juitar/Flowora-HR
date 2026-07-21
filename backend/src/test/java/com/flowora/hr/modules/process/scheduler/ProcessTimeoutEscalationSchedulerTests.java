package com.flowora.hr.modules.process.scheduler;

import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import com.flowora.hr.modules.process.service.ProcessTimeoutEscalationService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProcessTimeoutEscalationSchedulerTests {
    @Test
    void continuesScanningWhenOneTaskFails() {
        ProcessTaskMapper taskMapper = mock(ProcessTaskMapper.class);
        ProcessTimeoutEscalationService service = mock(ProcessTimeoutEscalationService.class);
        ProcessTimeoutEscalationScheduler scheduler =
                new ProcessTimeoutEscalationScheduler(taskMapper, service, 2);
        LocalDateTime scannedAt = LocalDateTime.of(2026, 7, 15, 14, 30);
        when(taskMapper.selectDueTaskIds(scannedAt, 2)).thenReturn(List.of(1L, 2L));
        when(service.escalateDueTask(1L, scannedAt)).thenReturn(true);
        when(service.escalateDueTask(2L, scannedAt)).thenThrow(new IllegalStateException("test"));

        assertThat(scheduler.scanDueTasks(scannedAt)).isEqualTo(1);

        verify(service).escalateDueTask(1L, scannedAt);
        verify(service).escalateDueTask(2L, scannedAt);
    }
}
