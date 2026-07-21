package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.AnnualLeaveGrantResult;
import com.flowora.hr.modules.attendance.dto.AnnualLeaveLifecycleCommand;
import com.flowora.hr.modules.attendance.entity.AnnualLeaveLifecycleConsumption;
import com.flowora.hr.modules.attendance.mapper.AnnualLeaveLifecycleConsumptionMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceAnnualLeaveApplicationServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceAnnualLeaveApplicationServiceTests {
    private final AnnualLeaveLifecycleConsumptionMapper consumptions =
            mock(AnnualLeaveLifecycleConsumptionMapper.class);
    private final LeaveBalanceService balances = mock(LeaveBalanceService.class);
    private final AttendanceAnnualLeaveApplicationService service =
            new AttendanceAnnualLeaveApplicationServiceImpl(consumptions, balances);

    @Test
    void appliesDepartureRecalculationUsingDepartureMonth() {
        when(balances.grantAnnual(7L, 7L, 2026, 5, 7)).thenReturn(
                new AnnualLeaveGrantResult(new BigDecimal("23.33"), new BigDecimal("-6.67"),
                        new BigDecimal("6.67")));

        var result = service.applyLifecycleEvent(new AnnualLeaveLifecycleCommand("event-1", "DEPARTURE_EFFECTIVE",
                7L, LocalDate.of(2021, 3, 10), LocalDate.of(2026, 7, 15)));

        assertEquals(new BigDecimal("23.33"), result.entitlementHours());
        assertEquals(new BigDecimal("6.67"), result.overdrawHours());
        assertTrue(result.manualSalaryAdjustmentRequired());
        verify(consumptions).insert(any(AnnualLeaveLifecycleConsumption.class));
    }

    @Test
    void returnsStoredResultForSameEvent() {
        AnnualLeaveLifecycleConsumption existing = new AnnualLeaveLifecycleConsumption();
        existing.setEventId("event-1");
        existing.setEventType("ONBOARDING_EFFECTIVE");
        existing.setEmployeeId(7L);
        existing.setHireDate(LocalDate.of(2026, 3, 10));
        existing.setEffectiveDate(LocalDate.of(2026, 3, 10));
        existing.setBalanceYear(2026);
        existing.setEntitlementHours(BigDecimal.ZERO.setScale(2));
        existing.setRemainingHours(new BigDecimal("-2.00"));
        existing.setOverdrawHours(new BigDecimal("2.00"));
        existing.setManualSalaryAdjustmentRequired(true);
        when(consumptions.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);

        var result = service.applyLifecycleEvent(new AnnualLeaveLifecycleCommand("event-1", "ONBOARDING_EFFECTIVE",
                7L, LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 10)));

        assertEquals(true, result.duplicate());
        assertEquals(new BigDecimal("2.00"), result.overdrawHours());
        assertTrue(result.manualSalaryAdjustmentRequired());
        verify(balances, never()).grantAnnual(any(), any(), anyInt(), anyInt(), anyInt());
    }

    @Test
    void rejectsReusedEventIdWithDifferentPayload() {
        AnnualLeaveLifecycleConsumption existing = new AnnualLeaveLifecycleConsumption();
        existing.setEventId("event-1");
        existing.setEventType("ONBOARDING_EFFECTIVE");
        existing.setEmployeeId(7L);
        existing.setHireDate(LocalDate.of(2026, 3, 10));
        existing.setEffectiveDate(LocalDate.of(2026, 3, 10));
        when(consumptions.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);

        assertThrows(BusinessException.class, () -> service.applyLifecycleEvent(
                new AnnualLeaveLifecycleCommand("event-1", "ONBOARDING_EFFECTIVE", 8L,
                        LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 10))));
    }
}
