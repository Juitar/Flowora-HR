package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.entity.AttendanceRecord;
import com.flowora.hr.modules.attendance.entity.DailySummary;
import com.flowora.hr.modules.attendance.mapper.AttendanceRecordMapper;
import com.flowora.hr.modules.attendance.mapper.DailySummaryMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.OvertimeRequestMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceDailySummaryServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceDailySummaryServiceImplTests {
    @Test
    void persistsRecalculationWithAnAtomicUpsert() {
        AttendanceRecordMapper records = mock(AttendanceRecordMapper.class);
        DailySummaryMapper summaries = mock(DailySummaryMapper.class);
        LeaveRequestMapper leaves = mock(LeaveRequestMapper.class);
        OvertimeRequestMapper overtime = mock(OvertimeRequestMapper.class);
        WorkCalendarQueryService calendar = mock(WorkCalendarQueryService.class);
        AttendanceRuleResolver rules = mock(AttendanceRuleResolver.class);
        LocalDate date = LocalDate.of(2026, 7, 20);
        when(records.selectList(any())).thenReturn(List.<AttendanceRecord>of());
        when(leaves.selectList(any())).thenReturn(List.of());
        when(overtime.selectList(any())).thenReturn(List.of());
        when(calendar.isWorkday(date)).thenReturn(true);
        when(rules.resolve(7L, date)).thenReturn(new AttendanceRuleResolver.AttendanceRule(
                1L, "FIXED", LocalTime.of(9, 0), LocalTime.of(18, 0),
                null, null, 0, 0, 0, false));
        DailySummary persisted = new DailySummary();
        persisted.setId(42L);
        when(summaries.selectByEmployeeAndWorkDateForUpdate(7L, date)).thenReturn(persisted);
        AttendanceDailySummaryService service = new AttendanceDailySummaryServiceImpl(records, summaries,
                leaves, overtime, calendar, rules, new AttendanceDailyResultCalculator(),
                new AttendanceDurationAllocator());

        DailySummary first = service.recalculate(7L, date);
        DailySummary second = service.recalculate(7L, date);

        ArgumentCaptor<DailySummary> saved = ArgumentCaptor.forClass(DailySummary.class);
        verify(summaries, org.mockito.Mockito.times(2)).upsert(saved.capture());
        verify(summaries, never()).selectOne(any());
        assertEquals(7L, saved.getValue().getEmployeeId());
        assertEquals(date, saved.getValue().getWorkDate());
        assertEquals("ABSENCE", saved.getValue().getAttendanceResult());
        assertSame(persisted, first);
        assertSame(persisted, second);
        assertEquals(first.getId(), second.getId());
    }
}
