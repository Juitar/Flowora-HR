package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.AttendanceDepartureCommand;
import com.flowora.hr.modules.attendance.dto.AttendanceDepartureResult;

public interface AttendanceDepartureApplicationService {
    AttendanceDepartureResult removeFromAttendanceGroups(AttendanceDepartureCommand command);
}
