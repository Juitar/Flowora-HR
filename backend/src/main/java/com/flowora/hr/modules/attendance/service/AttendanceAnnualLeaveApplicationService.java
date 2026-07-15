package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.AnnualLeaveLifecycleCommand;
import com.flowora.hr.modules.attendance.dto.AnnualLeaveLifecycleResult;

/** 单体内提供给员工档案/入转调离模块的年假生效 Facade，不暴露内部 HTTP。 */
public interface AttendanceAnnualLeaveApplicationService {
    AnnualLeaveLifecycleResult applyLifecycleEvent(AnnualLeaveLifecycleCommand command);
}
