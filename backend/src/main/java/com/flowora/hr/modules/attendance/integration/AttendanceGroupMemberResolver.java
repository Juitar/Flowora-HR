package com.flowora.hr.modules.attendance.integration;

import com.flowora.hr.modules.attendance.dto.AttendanceGroupCommand;

import java.util.List;

/** 将部门、职位、个人范围按组织/员工模块有效关系展开为考勤组成员快照。 */
public interface AttendanceGroupMemberResolver {
    List<ResolvedAttendanceGroupMember> resolve(List<AttendanceGroupCommand.Scope> scopes, Long operatorId);
}
