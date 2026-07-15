package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.report.mapper.ReportDataQualityIssueMapper;
import com.flowora.hr.modules.report.service.impl.ReportDataQualityQueryServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class ReportDataQualityQueryServiceTests {
    private final ReportDataQualityIssueMapper mapper = mock(ReportDataQualityIssueMapper.class);
    private final ReportDataQualityQueryService service = new ReportDataQualityQueryServiceImpl(mapper);

    @Test
    void returnsEmptyWithoutIssuingUnscopedQuery() {
        var result = service.page("2026-07", List.of("SALARY"), "OPEN",
                List.of(), List.of(), 1, 20);

        assertEquals(0, result.getTotal());
        verifyNoInteractions(mapper);
    }

    @Test
    void rejectsUnrecognizedDomainOrStatus() {
        assertThrows(BusinessException.class, () -> service.page("2026-07", List.of("SECRET"),
                "OPEN", List.of(1L), List.of(2L), 1, 20));
        assertThrows(BusinessException.class, () -> service.page("2026-07", List.of("SALARY"),
                "DELETED", List.of(1L), List.of(2L), 1, 20));
    }
}
