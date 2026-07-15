package com.flowora.hr.modules.salary.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record SalaryAccountView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                String accountName, String description, String scopeType,
                                String scopeValues, LocalDate effectiveDate, String status,
                                LocalDateTime createTime, LocalDateTime updateTime) {
}
