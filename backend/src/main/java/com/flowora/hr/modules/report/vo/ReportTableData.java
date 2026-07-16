package com.flowora.hr.modules.report.vo;

import com.flowora.hr.common.result.PageResult;

import java.util.List;

public record ReportTableData(List<String> headers, List<Integer> sensitiveColumns,
                              PageResult<List<?>> page) {
    public ReportTableData {
        headers = headers == null ? List.of() : List.copyOf(headers);
        sensitiveColumns = sensitiveColumns == null ? List.of() : List.copyOf(sensitiveColumns);
    }
}
