package com.flowora.hr.modules.report.dto;

import java.math.BigDecimal;
import java.util.Map;

public record HrDashboardData(String month, Map<String, BigDecimal> metrics) {
}
