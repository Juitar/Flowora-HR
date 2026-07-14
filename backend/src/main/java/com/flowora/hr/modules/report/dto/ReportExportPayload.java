package com.flowora.hr.modules.report.dto;

import java.util.List;

public record ReportExportPayload(
        String fileName,
        String sheetName,
        List<String> headers,
        List<? extends List<?>> rows,
        List<DataQualityViolation> qualityViolations
) {
    public ReportExportPayload {
        headers = List.copyOf(headers);
        rows = List.copyOf(rows);
        qualityViolations = List.copyOf(qualityViolations);
    }
}
