package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.attendance.entity.WorkCalendar;
import com.flowora.hr.modules.attendance.mapper.WorkCalendarMapper;
import com.flowora.hr.modules.attendance.service.WorkCalendarQueryService;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;

@Service
public class WorkCalendarQueryServiceImpl implements WorkCalendarQueryService {
    private final WorkCalendarMapper workCalendarMapper;

    public WorkCalendarQueryServiceImpl(WorkCalendarMapper workCalendarMapper) {
        this.workCalendarMapper = workCalendarMapper;
    }

    @Override
    public String resolveDayType(LocalDate date) {
        WorkCalendar configured = workCalendarMapper.selectOne(new LambdaQueryWrapper<WorkCalendar>()
                .eq(WorkCalendar::getCalendarDate, date));
        if (configured != null) {
            return configured.getDayType();
        }
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY ? "REST_DAY" : "WORKDAY";
    }
}
