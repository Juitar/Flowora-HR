package com.flowora.hr.modules.attendance.integration;

import java.util.List;

/** 认证/权限模块合入后提供当前用户、员工映射和数据范围。 */
public interface AttendanceCurrentUserGateway {
    Long currentUserId();

    Long currentEmployeeId();

    List<Long> resolveEmployeeScope(String permissionCode, List<Long> requestedEmployeeIds);
}
