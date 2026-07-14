package com.flowora.hr.modules.salary.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PayslipListView(Long id, String salaryMonth, BigDecimal netSalary,
                              String publishStatus, LocalDateTime firstReadTime) {
}
