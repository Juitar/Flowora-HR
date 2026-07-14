package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.EmployeeShiftCommand;
import com.flowora.hr.modules.attendance.entity.AttendanceGroup;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMapper;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMemberMapper;
import com.flowora.hr.modules.attendance.mapper.EmployeeShiftCalendarMapper;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.impl.EmployeeShiftCalendarServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeShiftCalendarServiceTests {
    private final EmployeeShiftCalendarMapper shiftMapper = mock(EmployeeShiftCalendarMapper.class);
    private final AttendanceGroupMapper groupMapper = mock(AttendanceGroupMapper.class);
    private final AttendanceGroupMemberMapper memberMapper = mock(AttendanceGroupMemberMapper.class);
    private final MonthlySummaryMapper monthlyMapper = mock(MonthlySummaryMapper.class);
    private final AttendanceDailySummaryService dailyService = mock(AttendanceDailySummaryService.class);
    private final AttendanceMonthlySummaryService monthlyService = mock(AttendanceMonthlySummaryService.class);
    private final EmployeeShiftCalendarService service = new EmployeeShiftCalendarServiceImpl(shiftMapper,
            groupMapper, memberMapper, monthlyMapper, dailyService, monthlyService);

    @Test
    void savesShiftOnlyWhenEmployeeBelongsToEnabledGroupOnDate() {
        when(monthlyMapper.selectOne(any())).thenReturn(null);
        when(groupMapper.selectById(2L)).thenReturn(group("FIXED"));
        when(memberMapper.selectCount(any())).thenReturn(1L);
        when(shiftMapper.selectOne(any())).thenReturn(null);

        service.save(command());

        verify(shiftMapper).insert(any(com.flowora.hr.modules.attendance.entity.EmployeeShiftCalendar.class));
    }

    @Test
    void recalculatesExistingUnlockedSummaryAfterShiftChange() {
        MonthlySummary monthly = new MonthlySummary();
        monthly.setStatus("CONFIRMED");
        when(monthlyMapper.selectOne(any())).thenReturn(monthly);
        when(groupMapper.selectById(2L)).thenReturn(group("FIXED"));
        when(memberMapper.selectCount(any())).thenReturn(1L);
        when(shiftMapper.selectOne(any())).thenReturn(null);

        service.save(command());

        verify(dailyService).recalculate(7L, LocalDate.of(2026, 7, 14));
        verify(monthlyService).generate(7L, "2026-07");
    }

    @Test
    void rejectsLockedMonthAndAmbiguousMembership() {
        MonthlySummary locked = new MonthlySummary();
        locked.setStatus("LOCKED");
        when(monthlyMapper.selectOne(any())).thenReturn(locked);

        assertThrows(BusinessException.class, () -> service.save(command()));
        verify(groupMapper, never()).selectById(any());

        when(monthlyMapper.selectOne(any())).thenReturn(null);
        when(groupMapper.selectById(2L)).thenReturn(group("FIXED"));
        when(memberMapper.selectCount(any())).thenReturn(2L);
        assertThrows(BusinessException.class, () -> service.save(command()));
    }

    private AttendanceGroup group(String workType) {
        AttendanceGroup group = new AttendanceGroup();
        group.setId(2L);
        group.setStatus("ENABLED");
        group.setWorkType(workType);
        return group;
    }

    private EmployeeShiftCommand command() {
        return new EmployeeShiftCommand(7L, LocalDate.of(2026, 7, 14), 2L,
                "FIXED", LocalTime.of(9, 0), LocalTime.of(18, 0),
                "SCHEDULED", "临时排班", 1L);
    }
}
