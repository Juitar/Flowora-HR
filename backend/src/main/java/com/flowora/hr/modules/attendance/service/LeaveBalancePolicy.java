package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;

@Component
public class LeaveBalancePolicy {
    private static final BigDecimal HOURS_PER_DAY = BigDecimal.valueOf(8);
    private static final BigDecimal HALF_HOUR = new BigDecimal("0.5");

    public BigDecimal calculateAnnualHours(int tenureYears, int activeMonthsInYear) {
        if (tenureYears < 0 || activeMonthsInYear < 0 || activeMonthsInYear > 12) {
            throw new BusinessException(2_07_005, "年假计算参数不合法");
        }
        int days = tenureYears < 1 ? 0 : tenureYears < 10 ? 5 : tenureYears < 20 ? 10 : 15;
        return BigDecimal.valueOf(days).multiply(HOURS_PER_DAY)
                .multiply(BigDecimal.valueOf(activeMonthsInYear))
                .divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
    }

    public void validateBalanceDeduction(BigDecimal hours) {
        if (hours == null || hours.signum() <= 0 || hours.remainder(HALF_HOUR).signum() != 0) {
            throw new BusinessException(2_07_005, "余额型假期必须按 0.5 小时的正数单位申请");
        }
    }

    public LocalDateTime compTimeExpireTime(YearMonth overtimeMonth) {
        return overtimeMonth.plusMonths(1).atEndOfMonth().atTime(LocalTime.MAX);
    }
}
