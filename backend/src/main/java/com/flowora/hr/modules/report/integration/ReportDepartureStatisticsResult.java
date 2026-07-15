package com.flowora.hr.modules.report.integration;

import java.time.LocalDateTime;

public record ReportDepartureStatisticsResult(int effectiveDepartureCount, LocalDateTime dataAsOf) {
}
