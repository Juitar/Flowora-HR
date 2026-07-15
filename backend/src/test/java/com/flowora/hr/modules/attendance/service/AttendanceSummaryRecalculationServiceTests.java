package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.entity.SummaryRecalcPending;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.mapper.SummaryRecalcPendingMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceSummaryRecalculationServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceSummaryRecalculationServiceTests {
    @Test
    void recordsPendingRangeInsteadOfChangingLockedMonthlySummary() {
        MonthlySummaryMapper monthlyMapper = mock(MonthlySummaryMapper.class);
        SummaryRecalcPendingMapper pendingMapper = mock(SummaryRecalcPendingMapper.class);
        AttendanceDailySummaryService daily = mock(AttendanceDailySummaryService.class);
        AttendanceMonthlySummaryService monthly = mock(AttendanceMonthlySummaryService.class);
        MonthlySummary locked = new MonthlySummary(); locked.setStatus("LOCKED");
        when(monthlyMapper.selectOne(any())).thenReturn(locked);
        AttendanceSummaryRecalculationService service = new AttendanceSummaryRecalculationServiceImpl(
                monthlyMapper, pendingMapper, daily, monthly);

        service.recalculateOrPend("evt-1", "LEAVE", 9L, 7L,
                LocalDate.of(2026, 7, 31), LocalDate.of(2026, 8, 1));

        verify(pendingMapper, org.mockito.Mockito.times(2)).insert(any(SummaryRecalcPending.class));
        verify(daily, never()).recalculate(any(), any());
        verify(monthly, never()).generate(any(), any());
    }
}
