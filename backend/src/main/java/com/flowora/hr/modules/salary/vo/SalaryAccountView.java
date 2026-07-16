package com.flowora.hr.modules.salary.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record SalaryAccountView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                String accountName, String description, String scopeType,
                                List<String> scopeValues, LocalDate effectiveDate, String status,
                                LocalDateTime createTime, LocalDateTime updateTime) {
}
