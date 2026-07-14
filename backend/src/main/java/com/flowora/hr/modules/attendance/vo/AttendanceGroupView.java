package com.flowora.hr.modules.attendance.vo;

import com.flowora.hr.modules.attendance.dto.AttendanceGroupCommand;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record AttendanceGroupView(
        Long id, String groupName, String workType,
        LocalTime workStartTime, LocalTime workEndTime,
        LocalTime checkinStartTime, LocalTime checkoutEndTime,
        Integer flexibleMinutes, Integer lateThresholdMinutes, Integer earlyLeaveThresholdMinutes,
        Boolean needGps, String status, LocalDateTime createTime, LocalDateTime updateTime,
        List<AttendanceGroupCommand.Scope> scopes, List<AttendanceGroupCommand.Point> points
) {
}
