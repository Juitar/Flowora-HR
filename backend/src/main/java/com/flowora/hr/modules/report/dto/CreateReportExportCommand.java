package com.flowora.hr.modules.report.dto;

import java.util.Map;

public record CreateReportExportCommand(
        String reportType,
        Long requesterId,
        String requestId,
        Map<String, Object> queryParams
) {
}
