package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.LeaveBalance;
import com.flowora.hr.modules.attendance.mapper.LeaveBalanceDetailMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveBalanceMapper;
import com.flowora.hr.modules.attendance.service.impl.LeaveBalanceServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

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

    private LeaveBalance balance(String remaining) {
        LeaveBalance balance = new LeaveBalance();
        balance.setTotalHours(new BigDecimal("8.0"));
        balance.setUsedHours(BigDecimal.ZERO);
        balance.setFrozenHours(BigDecimal.ZERO);
        balance.setRemainingHours(new BigDecimal(remaining));
        balance.setVersion(0);
        return balance;
    }
}
