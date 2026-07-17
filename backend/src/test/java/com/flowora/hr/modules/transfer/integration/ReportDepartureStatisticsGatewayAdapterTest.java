package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.report.integration.ReportDepartureStatisticsQuery;
import com.flowora.hr.modules.report.integration.ReportDepartureStatisticsGateway;
import com.flowora.hr.modules.transfer.dto.AuthorizedScope;
import com.flowora.hr.modules.transfer.dto.EffectiveDepartureCountQuery;
import com.flowora.hr.modules.transfer.service.TransferDepartureStatisticsFacade;
import com.flowora.hr.modules.transfer.vo.EffectiveDepartureCountResult;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportDepartureStatisticsGatewayAdapterTest {
    @Test
    void delegatesMonthAuthorizedDepartmentsAndRequestIdToTransferFacade() {
        TransferDepartureStatisticsFacade departureStatistics = mock(TransferDepartureStatisticsFacade.class);
        ReportDepartureStatisticsGatewayAdapter adapter = new ReportDepartureStatisticsGatewayAdapter(departureStatistics);
        when(departureStatistics.countEffectiveDepartures(org.mockito.ArgumentMatchers.any())).thenReturn(
                new EffectiveDepartureCountResult(YearMonth.of(2026, 7), 3, 9L, "report-request-1"));
        LocalDateTime before = LocalDateTime.now();

        var result = adapter.query(new ReportDepartureStatisticsQuery(
                "2026-07", List.of(10L, 20L), 99L, "report-request-1"));

        var query = forClass(EffectiveDepartureCountQuery.class);
        verify(departureStatistics).countEffectiveDepartures(query.capture());
        AuthorizedScope scope = query.getValue().authorizedScope();
        assertEquals(YearMonth.of(2026, 7), query.getValue().statMonth());
        assertEquals("report-request-1", query.getValue().requestId());
        assertEquals("DEPT_ONLY", scope.scopeType());
        assertEquals(Set.of(10L, 20L), scope.departmentIds());
        assertEquals(Set.of(), scope.employeeIds());
        assertEquals(3, result.effectiveDepartureCount());
        assertTrue(!result.dataAsOf().isBefore(before));
    }

    @Test
    void mapsAnEmptyAuthorizedDepartmentScopeToAllEmployees() {
        TransferDepartureStatisticsFacade departureStatistics = mock(TransferDepartureStatisticsFacade.class);
        ReportDepartureStatisticsGatewayAdapter adapter = new ReportDepartureStatisticsGatewayAdapter(departureStatistics);
        when(departureStatistics.countEffectiveDepartures(org.mockito.ArgumentMatchers.any())).thenReturn(
                new EffectiveDepartureCountResult(YearMonth.of(2026, 7), 4, null, "report-request-2"));

        adapter.query(new ReportDepartureStatisticsQuery("2026-07", List.of(), 99L, "report-request-2"));

        var query = forClass(EffectiveDepartureCountQuery.class);
        verify(departureStatistics).countEffectiveDepartures(query.capture());
        assertEquals("ALL_EMPLOYEE", query.getValue().authorizedScope().scopeType());
        assertEquals(Set.of(), query.getValue().authorizedScope().departmentIds());
    }

    @Test
    void registersExactlyOneReportGatewayBean() {
        new ApplicationContextRunner()
                .withBean(TransferDepartureStatisticsFacade.class, () -> mock(TransferDepartureStatisticsFacade.class))
                .withUserConfiguration(ReportDepartureStatisticsGatewayAdapter.class)
                .run(context -> assertEquals(1, context.getBeansOfType(ReportDepartureStatisticsGateway.class).size()));
    }
}
