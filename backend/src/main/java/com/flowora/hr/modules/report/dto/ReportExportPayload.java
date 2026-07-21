package com.flowora.hr.modules.report.dto;

import java.util.List;

public record ReportExportPayload(
        String fileName,
        String sheetName,
        List<String> headers,
        List<? extends List<?>> rows,
        List<DataQualityViolation> qualityViolations,
        List<DataQualitySubject> qualitySubjects
) {
    public ReportExportPayload(String fileName, String sheetName, List<String> headers,
                               List<? extends List<?>> rows, List<DataQualityViolation> qualityViolations) {
        this(fileName, sheetName, headers, rows, qualityViolations,
                qualityViolations.stream().map(item -> new DataQualitySubject(
                                item.dataDomain(), item.sourceType(), item.sourceId()))
                        .distinct().toList());
    }

    public ReportExportPayload {
        headers = List.copyOf(headers);
        rows = List.copyOf(rows);
        qualityViolations = List.copyOf(qualityViolations);
        qualitySubjects = List.copyOf(qualitySubjects);
    }
}
