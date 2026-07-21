package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.LeaveApplicationCommand;
import com.flowora.hr.modules.attendance.dto.OvertimeApplicationCommand;
import com.flowora.hr.modules.attendance.dto.RepairApplicationCommand;
import com.flowora.hr.modules.attendance.entity.LeaveRequest;
import com.flowora.hr.modules.attendance.entity.OvertimeRequest;
import com.flowora.hr.modules.attendance.entity.RepairRequest;

public interface AttendanceApplicationService {
    LeaveRequest submitLeave(Long employeeId, Long applicantUserId, LeaveApplicationCommand command);

    OvertimeRequest submitOvertime(Long employeeId, Long applicantUserId, OvertimeApplicationCommand command);

    RepairRequest submitRepair(Long employeeId, Long applicantUserId, RepairApplicationCommand command);
}
