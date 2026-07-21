package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.EmployeeShiftCommand;
import com.flowora.hr.modules.attendance.entity.EmployeeShiftCalendar;

public interface EmployeeShiftCalendarService {
    EmployeeShiftCalendar save(EmployeeShiftCommand command);

    EmployeeShiftCalendar update(Long shiftId, EmployeeShiftCommand command);
}
