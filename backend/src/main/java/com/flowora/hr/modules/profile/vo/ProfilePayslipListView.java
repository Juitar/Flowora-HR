package com.flowora.hr.modules.profile.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProfilePayslipListView(
        String id,
        String salaryMonth,
        BigDecimal netSalary,
        String publishStatus,
        LocalDateTime firstReadTime
) {
}
