package com.flowora.hr.modules.salary.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PayslipListView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                              String salaryMonth, BigDecimal netSalary,
                              String publishStatus, LocalDateTime firstReadTime) {
}
