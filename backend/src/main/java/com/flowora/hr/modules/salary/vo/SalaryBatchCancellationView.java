package com.flowora.hr.modules.salary.vo;

import java.time.LocalDateTime;

public record SalaryBatchCancellationView(Long id, String status, LocalDateTime canceledTime,
                                          Long cancelOperatorId, String cancelReason, Integer version) {
}
