package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.entity.RepairRequest;

public interface AttendanceRepairApprovalService {
    void applyApprovedRepair(RepairRequest request);

    void applyApprovedRepair(RepairRequest request, String eventId);
}
