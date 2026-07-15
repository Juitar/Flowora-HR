package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.event.AttendanceApprovalCompletedEvent;

public interface AttendanceRepairApprovalEventHandler {
    boolean handle(AttendanceApprovalCompletedEvent event);
}
