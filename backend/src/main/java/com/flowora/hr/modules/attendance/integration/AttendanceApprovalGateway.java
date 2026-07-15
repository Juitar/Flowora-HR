package com.flowora.hr.modules.attendance.integration;

/** 审批中心 ProcessApplicationService.start(...) 的考勤消费侧适配端口。 */
public interface AttendanceApprovalGateway {
    AttendanceApprovalStartResult start(AttendanceApprovalStartRequest request);
}
