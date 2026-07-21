package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LeaveBalancePolicyTests {
    private final LeaveBalancePolicy policy = new LeaveBalancePolicy();

    @Test
    void calculatesAnnualLeaveByTenureAndActiveMonths() {
        assertEquals(new BigDecimal("0.00"), policy.calculateAnnualHours(0, 12));
        assertEquals(new BigDecimal("20.00"), policy.calculateAnnualHours(2, 6));
        assertEquals(new BigDecimal("120.00"), policy.calculateAnnualHours(20, 12));
    }

    @Test
    void validatesHalfHourDeductionAndCompTimeExpiry() {
        policy.validateBalanceDeduction(new BigDecimal("1.5"));
        assertThrows(BusinessException.class, () -> policy.validateBalanceDeduction(new BigDecimal("1.25")));
        assertEquals(YearMonth.of(2026, 8).atEndOfMonth(),
                policy.compTimeExpireTime(YearMonth.of(2026, 7)).toLocalDate());
    }
}
