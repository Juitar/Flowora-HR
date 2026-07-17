package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.report.integration.ReportDepartureStatisticsGateway;
import com.flowora.hr.modules.report.integration.ReportDepartureStatisticsQuery;
import com.flowora.hr.modules.report.integration.ReportDepartureStatisticsResult;
import com.flowora.hr.modules.transfer.dto.AuthorizedScope;
import com.flowora.hr.modules.transfer.dto.EffectiveDepartureCountQuery;
import com.flowora.hr.modules.transfer.service.TransferDepartureStatisticsFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashSet;
import java.util.Set;

/** Bridges the report consumer port to the transfer module's departure statistics facade. */
@Component
@RequiredArgsConstructor
public class ReportDepartureStatisticsGatewayAdapter implements ReportDepartureStatisticsGateway {
    private final TransferDepartureStatisticsFacade departureStatistics;

    @Override
    public ReportDepartureStatisticsResult query(ReportDepartureStatisticsQuery query) {
        if (query == null || query.requesterId() == null) {
            throw new IllegalStateException("Report caller is required");
        }
        Set<Long> departmentIds = new LinkedHashSet<>(query.authorizedDepartmentIds());
        var result = departureStatistics.countEffectiveDepartures(new EffectiveDepartureCountQuery(
                YearMonth.parse(query.statisticsMonth()),
                new AuthorizedScope(departmentIds.isEmpty() ? "ALL_EMPLOYEE" : "DEPT_ONLY", departmentIds, Set.of(), null),
                query.requestId()));
        return new ReportDepartureStatisticsResult(Math.toIntExact(result.effectiveDepartureCount()), LocalDateTime.now());
    }
}
