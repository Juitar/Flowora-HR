package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.ReportQualityResponse;
import com.flowora.hr.modules.report.dto.TrustedReportValue;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class TrustedReportFallbackPolicy {
    public <T> ReportQualityResponse<T> build(T currentData, LocalDateTime currentAsOf,
                                              int errorCount, TrustedReportValue<T> lastValid) {
        if (errorCount < 0) {
            throw new IllegalArgumentException("errorCount must not be negative");
        }
        if (errorCount == 0) {
            return new ReportQualityResponse<>(currentData, "VALID", currentAsOf,
                    0, false, null);
        }
        if (lastValid != null) {
            return new ReportQualityResponse<>(lastValid.data(), "DEGRADED", lastValid.dataAsOf(),
                    errorCount, true, "当前数据存在关键异常，已返回最近可信快照");
        }
        return new ReportQualityResponse<>(null, "INVALID", currentAsOf,
                errorCount, false, "数据校验中或暂不可用");
    }
}
