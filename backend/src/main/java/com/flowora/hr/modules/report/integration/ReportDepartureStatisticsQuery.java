package com.flowora.hr.modules.report.integration;

import java.util.List;

public record ReportDepartureStatisticsQuery(String statisticsMonth,
                                             List<Long> authorizedDepartmentIds,
                                             Long requesterId,
                                             String requestId) {
}
