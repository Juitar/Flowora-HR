package com.flowora.hr.modules.salary.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record SalaryAccountView(Long id, String accountName, String description, String scopeType,
                                String scopeValues, LocalDate effectiveDate, String status,
                                LocalDateTime createTime, LocalDateTime updateTime) {
}
