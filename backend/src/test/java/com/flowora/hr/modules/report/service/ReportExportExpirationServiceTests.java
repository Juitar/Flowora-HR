package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.mapper.ReportExportTaskMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportExportExpirationServiceTests {
    private final ReportExportTaskMapper mapper = mock(ReportExportTaskMapper.class);
    private final ReportExportExpirationService service = new ReportExportExpirationService(mapper);

    @Test
    void expiresOnlyDueSuccessfulTasksThroughConditionalSql() {
        LocalDateTime now = LocalDateTime.of(2026, 7, 22, 3, 30);
        when(mapper.expireDue(now)).thenReturn(3);

        assertEquals(3, service.expireDue(now));
        verify(mapper).expireDue(now);
    }
}
