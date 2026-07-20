package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.CheckinCommand;
import com.flowora.hr.modules.attendance.vo.CheckinResult;
import com.flowora.hr.modules.attendance.vo.TodayCheckinStatusView;

public interface AttendanceCheckinService {
    TodayCheckinStatusView todayStatus(Long employeeId);

    CheckinResult checkin(Long employeeId, CheckinCommand command);
}
