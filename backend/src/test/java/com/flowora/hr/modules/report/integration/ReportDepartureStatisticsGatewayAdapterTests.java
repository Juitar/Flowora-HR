package com.flowora.hr.modules.report.integration;

import com.flowora.hr.modules.transfer.dto.EffectiveDepartureCountQuery;
import com.flowora.hr.modules.transfer.service.TransferDepartureStatisticsFacade;
import com.flowora.hr.modules.transfer.vo.EffectiveDepartureCountResult;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportDepartureStatisticsGatewayAdapterTests {
    private final TransferDepartureStatisticsFacade departures = mock(TransferDepartureStatisticsFacade.class);
    private final ReportDepartureStatisticsGatewayAdapter adapter =
            new ReportDepartureStatisticsGatewayAdapter(departures);

    @Test
    void delegatesFrozenDepartmentScopeToTransferFacade() {
        when(departures.countEffectiveDepartures(any())).thenReturn(
                new EffectiveDepartureCountResult(YearMonth.of(2026, 7), 3, 9L, "report-1"));

        ReportDepartureStatisticsResult result = adapter.query(
                new ReportDepartureStatisticsQuery("2026-07", List.of(10L, 20L), 7L, "report-1"));

        assertEquals(3, result.effectiveDepartureCount());
        EffectiveDepartureCountQuery expected = new EffectiveDepartureCountQuery(YearMonth.of(2026, 7),
                new com.flowora.hr.modules.transfer.dto.AuthorizedScope(
                        "DEPT_ONLY", java.util.Set.of(10L, 20L), java.util.Set.of(), null), "report-1");
        verify(departures).countEffectiveDepartures(expected);
    }

    @Test
    void mapsEmptyDepartmentScopeToAllEmployeeScope() {
        when(departures.countEffectiveDepartures(any())).thenReturn(
                new EffectiveDepartureCountResult(YearMonth.of(2026, 7), 1, null, "report-2"));

        assertEquals(1, adapter.query(
                new ReportDepartureStatisticsQuery("2026-07", List.of(), 7L, "report-2"))
                .effectiveDepartureCount());

        verify(departures).countEffectiveDepartures(new EffectiveDepartureCountQuery(YearMonth.of(2026, 7),
                new com.flowora.hr.modules.transfer.dto.AuthorizedScope(
                        "ALL_EMPLOYEE", java.util.Set.of(), java.util.Set.of(), null), "report-2"));
    }
}
