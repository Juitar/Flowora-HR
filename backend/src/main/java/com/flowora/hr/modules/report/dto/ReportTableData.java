package com.flowora.hr.modules.report.dto;

import com.flowora.hr.common.result.PageResult;

import java.util.List;

public record ReportTableData(List<String> headers, PageResult<List<?>> page) {
}
