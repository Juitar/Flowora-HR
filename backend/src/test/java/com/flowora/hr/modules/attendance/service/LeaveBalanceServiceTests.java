package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.LeaveBalance;
import com.flowora.hr.modules.attendance.entity.LeaveBalanceDetail;
import com.flowora.hr.modules.attendance.mapper.LeaveBalanceDetailMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveBalanceMapper;
import com.flowora.hr.modules.attendance.service.impl.LeaveBalanceServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LeaveBalanceServiceTests {
    @Test
    void freezesAvailableBalanceWithOptimisticUpdate() {
        LeaveBalanceMapper balances = mock(LeaveBalanceMapper.class);
        LeaveBalanceDetailMapper details = mock(LeaveBalanceDetailMapper.class);
        LeaveBalance balance = balance("8.0");
        when(balances.selectOne(any(LambdaQueryWrapper.class))).thenReturn(balance);
        when(balances.updateById(balance)).thenReturn(1);

        new LeaveBalanceServiceImpl(balances, details, new LeaveBalancePolicy())
                .freeze(1L, "ANNUAL", 2026, new BigDecimal("2.0"));

        assertEquals(new BigDecimal("6.0"), balance.getRemainingHours());
        assertEquals(new BigDecimal("2.0"), balance.getFrozenHours());
    }

    @Test
    void rejectsFreezeWhenBalanceIsInsufficient() {
        LeaveBalanceMapper balances = mock(LeaveBalanceMapper.class);
        LeaveBalanceDetailMapper details = mock(LeaveBalanceDetailMapper.class);
        when(balances.selectOne(any(LambdaQueryWrapper.class))).thenReturn(balance("1.0"));

        assertThrows(BusinessException.class, () -> new LeaveBalanceServiceImpl(balances, details, new LeaveBalancePolicy())
                .freeze(1L, "ANNUAL", 2026, new BigDecimal("2.0")));
    }

    @Test
    void freezesCompTimeAgainstTheExactExpiringDetail() {
        LeaveBalanceMapper balances = mock(LeaveBalanceMapper.class);
        LeaveBalanceDetailMapper details = mock(LeaveBalanceDetailMapper.class);
        LeaveBalance balance = balance("8.0");
        LeaveBalanceDetail detail = detail("8.0", "0.0", LocalDateTime.now().plusDays(1));
        when(balances.selectOne(any(LambdaQueryWrapper.class))).thenReturn(balance);
        when(balances.updateById(balance)).thenReturn(1);
        when(details.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(detail));

        new LeaveBalanceServiceImpl(balances, details, new LeaveBalancePolicy())
                .freeze(1L, "COMP_TIME", 2026, new BigDecimal("2.0"));

        assertEquals(new BigDecimal("6.0"), detail.getRemainingHours());
        assertEquals(new BigDecimal("2.0"), detail.getFrozenHours());
        assertEquals(new BigDecimal("6.0"), balance.getRemainingHours());
        assertEquals(new BigDecimal("2.0"), balance.getFrozenHours());
    }

    @Test
    void releasedFrozenCompTimeDoesNotReturnToAvailableBalanceAfterExpiry() {
        LeaveBalanceMapper balances = mock(LeaveBalanceMapper.class);
        LeaveBalanceDetailMapper details = mock(LeaveBalanceDetailMapper.class);
        LeaveBalance balance = balance("0.0");
        balance.setFrozenHours(new BigDecimal("2.0"));
        LeaveBalanceDetail detail = detail("0.0", "2.0", LocalDateTime.now().minusDays(1));
        when(balances.selectOne(any(LambdaQueryWrapper.class))).thenReturn(balance);
        when(balances.updateById(balance)).thenReturn(1);
        when(details.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(detail));

        new LeaveBalanceServiceImpl(balances, details, new LeaveBalancePolicy())
                .releaseFrozen(1L, "COMP_TIME", 2026, new BigDecimal("2.0"));

        assertEquals(0, balance.getRemainingHours().compareTo(BigDecimal.ZERO));
        assertEquals(0, balance.getFrozenHours().compareTo(BigDecimal.ZERO));
        assertEquals("EXPIRED", detail.getStatus());
    }

    @Test
    void reportsOverdrawHoursWhenDepartureRecalculationReducesUsedEntitlement() {
        LeaveBalanceMapper balances = mock(LeaveBalanceMapper.class);
        LeaveBalanceDetailMapper details = mock(LeaveBalanceDetailMapper.class);
        LeaveBalance balance = balance("10.00");
        balance.setTotalHours(new BigDecimal("40.00"));
        balance.setUsedHours(new BigDecimal("30.00"));
        LeaveBalanceDetail existing = new LeaveBalanceDetail();
        existing.setGrantHours(new BigDecimal("40.00"));
        when(details.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);
        when(balances.selectOne(any(LambdaQueryWrapper.class))).thenReturn(balance);
        when(balances.updateById(balance)).thenReturn(1);

        var result = new LeaveBalanceServiceImpl(balances, details, new LeaveBalancePolicy())
                .grantAnnual(1L, 1L, 2026, 5, 7);

        assertEquals(new BigDecimal("23.33"), result.entitlementHours());
        assertEquals(new BigDecimal("-6.67"), result.remainingHours());
        assertEquals(new BigDecimal("6.67"), result.overdrawHours());
        assertEquals("USED_UP", existing.getStatus());
    }

    private LeaveBalance balance(String remaining) {
        LeaveBalance balance = new LeaveBalance();
        balance.setTotalHours(new BigDecimal("8.0"));
        balance.setUsedHours(BigDecimal.ZERO);
        balance.setFrozenHours(BigDecimal.ZERO);
        balance.setRemainingHours(new BigDecimal(remaining));
        balance.setVersion(0);
        return balance;
    }

    private LeaveBalanceDetail detail(String remaining, String frozen, LocalDateTime expireTime) {
        LeaveBalanceDetail detail = new LeaveBalanceDetail();
        detail.setEmployeeId(1L);
        detail.setLeaveType("COMP_TIME");
        detail.setBalanceYear(2026);
        detail.setUsedHours(BigDecimal.ZERO);
        detail.setRemainingHours(new BigDecimal(remaining));
        detail.setFrozenHours(new BigDecimal(frozen));
        detail.setExpireTime(expireTime);
        detail.setStatus("VALID");
        return detail;
    }
}
