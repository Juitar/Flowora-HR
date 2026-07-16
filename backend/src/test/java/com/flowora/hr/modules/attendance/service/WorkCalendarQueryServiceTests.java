package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.attendance.entity.WorkCalendar;
import com.flowora.hr.modules.attendance.mapper.WorkCalendarMapper;
import com.flowora.hr.modules.attendance.service.impl.WorkCalendarQueryServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WorkCalendarQueryServiceTests {
    @Test
    void usesWeekdayFallbackWhenNoCalendarRowExists() {
        WorkCalendarMapper mapper = mock(WorkCalendarMapper.class);
        when(mapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        WorkCalendarQueryService service = new WorkCalendarQueryServiceImpl(mapper);

        assertEquals("WORKDAY", service.resolveDayType(LocalDate.of(2026, 7, 14)));
        assertEquals("REST_DAY", service.resolveDayType(LocalDate.of(2026, 7, 12)));
    }

    @Test
    void configuredCalendarOverridesWeekdayFallback() {
        WorkCalendarMapper mapper = mock(WorkCalendarMapper.class);
        WorkCalendar calendar = new WorkCalendar();
        calendar.setDayType("HOLIDAY");
        when(mapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(calendar);

        assertEquals("HOLIDAY", new WorkCalendarQueryServiceImpl(mapper)
                .resolveDayType(LocalDate.of(2026, 7, 14)));
    }

    @Test
    void adjustedWorkdayIsTreatedAsWorkday() {
        WorkCalendarMapper mapper = mock(WorkCalendarMapper.class);
        WorkCalendar calendar = new WorkCalendar();
        calendar.setDayType("ADJUSTED_WORKDAY");
        when(mapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(calendar);

        assertEquals(true, new WorkCalendarQueryServiceImpl(mapper)
                .isWorkday(LocalDate.of(2026, 7, 12)));
    }
}
