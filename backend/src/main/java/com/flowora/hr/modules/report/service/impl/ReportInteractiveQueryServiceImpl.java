package com.flowora.hr.modules.report.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.report.dto.DataQualityViolation;
import com.flowora.hr.modules.report.dto.ReportExportPayload;
import com.flowora.hr.modules.report.vo.ReportQualityResponse;
import com.flowora.hr.modules.report.vo.ReportTableData;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.service.ReportExportDataProvider;
import com.flowora.hr.modules.report.service.ReportInteractiveQueryService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;

@Service
public class ReportInteractiveQueryServiceImpl implements ReportInteractiveQueryService {
    private final List<ReportExportDataProvider> providers;

    public ReportInteractiveQueryServiceImpl(List<ReportExportDataProvider> providers) {
        this.providers = providers;
    }

    @Override
    public ReportQualityResponse<ReportTableData> query(String reportType, Map<String, Object> params,
                                                        Long requesterId, long page, long size) {
        if (page < 1 || size < 1 || size > 200) throw new BusinessException(2_12_002, "报表分页参数不合法");
        ReportExportDataProvider provider = providers.stream().filter(item -> item.supports(reportType))
                .findFirst().orElseThrow(() -> new BusinessException(2_12_002, "报表查询类型尚未装配"));
        ReportExportTask context = new ReportExportTask();
        context.setReportType(reportType);
        context.setRequesterId(requesterId);
        ReportExportPayload payload = provider.load(context, params);
        List<DataQualityViolation> errors = payload.qualityViolations().stream()
                .filter(item -> "ERROR".equals(item.severity())).toList();
        LocalDateTime now = LocalDateTime.now();
        if (!errors.isEmpty()) {
            return new ReportQualityResponse<>(null, "INVALID", now, errors.size(), false,
                    "当前范围存在关键数据异常，未返回不可信明细");
        }
        int from = Math.toIntExact(Math.min(payload.rows().size(), (page - 1) * size));
        int to = Math.toIntExact(Math.min(payload.rows().size(), from + size));
        List<List<?>> records = new ArrayList<>();
        for (List<?> row : payload.rows().subList(from, to)) records.add(safeIdentifiers(payload.headers(), row));
        ReportTableData data = new ReportTableData(payload.headers(), sensitiveColumns(reportType),
                new PageResult<>(payload.rows().size(), page, size, records));
        return new ReportQualityResponse<>(data, "VALID", now, 0, false, null);
    }

    private List<?> safeIdentifiers(List<String> headers, List<?> row) {
        List<Object> values = new ArrayList<>(row);
        for (int index = 0; index < Math.min(headers.size(), values.size()); index++) {
            Object value = values.get(index);
            if (headers.get(index).toUpperCase().endsWith("ID") && value instanceof Long identifier) {
                values.set(index, identifier.toString());
            }
        }
        return values;
    }

    private List<Integer> sensitiveColumns(String reportType) {
        return switch (reportType) {
            case "SALARY_DETAIL" -> List.of(11);
            case "COST_ANALYSIS" -> List.of(5, 6, 7);
            default -> List.of();
        };
    }
}
