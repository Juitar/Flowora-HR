package com.flowora.hr.modules.attendance.facade;

import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MyMonthlyAttendanceSummaryFacadeImplTests {
    private final CurrentUserProvider users = mock(CurrentUserProvider.class);
    private final MonthlySummaryMapper summaries = mock(MonthlySummaryMapper.class);
    private final MyMonthlyAttendanceSummaryFacade facade = new MyMonthlyAttendanceSummaryFacadeImpl(users, summaries);

    @Test
    void mapsOnlyTheCurrentUsersMonthlySummary() {
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "employee-10", Set.of()));
        MonthlySummary entity = new MonthlySummary();
        entity.setWorkDays(new BigDecimal("21")); entity.setActualWorkDays(new BigDecimal("20"));
        entity.setLateCount(2); entity.setLateMinutes(15); entity.setEarlyLeaveCount(1); entity.setEarlyLeaveMinutes(8);
        entity.setLeaveDays(new BigDecimal("1")); entity.setOvertimeHours(new BigDecimal("4.5"));
        entity.setAbsenceDays(BigDecimal.ZERO); entity.setCompTimeHours(new BigDecimal("2")); entity.setStatus("CONFIRMED");
        when(summaries.selectOne(any())).thenReturn(entity);

        MyMonthlyAttendanceSummary result = facade.queryMyMonthlySummary(YearMonth.of(2026, 7));

        assertEquals(new BigDecimal("21"), result.scheduledWorkDays());
        assertEquals(2, result.lateCount());
        assertEquals("CONFIRMED", result.status());
        verify(summaries).selectOne(any());
    }

    @Test
    void returnsEmptyResultWithoutAnEmployeeBinding() {
        when(users.currentUser()).thenReturn(new CurrentUser(10L, null, "unbound", Set.of()));

        assertNull(facade.queryMyMonthlySummary(YearMonth.of(2026, 7)));

        verifyNoInteractions(summaries);
    }

    @Test
    void returnsEmptyResultWhenTheCurrentUserHasNoMonthlySummary() {
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "employee-10", Set.of()));
        when(summaries.selectOne(any())).thenReturn(null);

        assertNull(facade.queryMyMonthlySummary(YearMonth.of(2026, 7)));
    }
}
