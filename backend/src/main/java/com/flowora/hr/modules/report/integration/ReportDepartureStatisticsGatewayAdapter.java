package com.flowora.hr.modules.report.integration;

import com.flowora.hr.modules.transfer.dto.AuthorizedScope;
import com.flowora.hr.modules.transfer.dto.EffectiveDepartureCountQuery;
import com.flowora.hr.modules.transfer.service.TransferDepartureStatisticsFacade;
import com.flowora.hr.modules.transfer.vo.EffectiveDepartureCountResult;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 把报表控制器已解析的授权部门范围交给入转调离公开 Facade。
 * 本适配器不读取登录上下文，也不访问 transfer 表或 Mapper。
 */
@Component
public class ReportDepartureStatisticsGatewayAdapter implements ReportDepartureStatisticsGateway {
    private final TransferDepartureStatisticsFacade departures;

    public ReportDepartureStatisticsGatewayAdapter(TransferDepartureStatisticsFacade departures) {
        this.departures = departures;
    }

    @Override
    public ReportDepartureStatisticsResult query(ReportDepartureStatisticsQuery query) {
        if (query == null || query.statisticsMonth() == null || query.statisticsMonth().isBlank()
                || query.requesterId() == null || query.requesterId() <= 0
                || query.requestId() == null || query.requestId().isBlank()) {
            throw new IllegalArgumentException("报表离职统计查询上下文不完整");
        }
        Set<Long> departmentIds = normalized(query.authorizedDepartmentIds());
        String scopeType = departmentIds.isEmpty() ? "ALL_EMPLOYEE" : "DEPT_ONLY";
        EffectiveDepartureCountResult result = departures.countEffectiveDepartures(
                new EffectiveDepartureCountQuery(YearMonth.parse(query.statisticsMonth()),
                        new AuthorizedScope(scopeType, departmentIds, Set.of(), null), query.requestId()));
        if (result == null || result.effectiveDepartureCount() < 0
                || !YearMonth.parse(query.statisticsMonth()).equals(result.statMonth())
                || !query.requestId().equals(result.requestId())) {
            throw new IllegalStateException("入转调离模块返回的离职统计结果不完整");
        }
        return new ReportDepartureStatisticsResult(
                Math.toIntExact(result.effectiveDepartureCount()), LocalDateTime.now());
    }

    private Set<Long> normalized(List<Long> values) {
        if (values == null || values.isEmpty()) return Set.of();
        LinkedHashSet<Long> result = new LinkedHashSet<>();
        for (Long value : values) {
            if (value == null || value <= 0 || !result.add(value)) {
                throw new IllegalArgumentException("报表离职统计部门范围不合法");
            }
        }
        return Set.copyOf(result);
    }
}
