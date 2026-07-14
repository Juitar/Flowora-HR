package com.flowora.hr.modules.report.dto;

import java.time.LocalDateTime;

public record TrustedReportValue<T>(T data, LocalDateTime dataAsOf) {
}
