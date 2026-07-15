package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.WorkCalendarCommand;
import com.flowora.hr.modules.attendance.entity.WorkCalendar;

import java.util.List;

public interface WorkCalendarService {
    List<WorkCalendar> listMonth(String month);

    List<WorkCalendar> saveAll(List<WorkCalendarCommand> commands, Long operatorId);

    WorkCalendar update(Long id, WorkCalendarCommand command, Long operatorId);
}
