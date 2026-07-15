package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.CheckinCommand;
import com.flowora.hr.modules.attendance.vo.CheckinResult;

public interface AttendanceCheckinService {
    CheckinResult checkin(Long employeeId, CheckinCommand command);
}
