package com.flowora.hr.modules.attendance.integration;

/** 为后台考勤校正任务提供受审计的系统操作人，不使用伪造用户 ID。 */
public interface AttendanceSystemActorGateway {
    Long systemOperatorId(String taskCode);
}
