package com.flowora.hr.modules.report.dto;

public record DataQualitySubject(
        String dataDomain,
        String sourceType,
        Long sourceId
) {
}
