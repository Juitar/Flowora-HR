package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.CheckinCommand;
import com.flowora.hr.modules.attendance.dto.CheckinResult;

public interface AttendanceCheckinService {
    CheckinResult checkin(Long employeeId, CheckinCommand command);
}
