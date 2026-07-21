package com.flowora.hr.modules.attendance.vo;

import com.flowora.hr.modules.attendance.dto.AttendanceGroupCommand;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record AttendanceGroupView(
        @JsonSerialize(using = ToStringSerializer.class) Long id, String groupName, String workType,
        LocalTime workStartTime, LocalTime workEndTime,
        LocalTime checkinStartTime, LocalTime checkoutEndTime,
        Integer flexibleMinutes, Integer lateThresholdMinutes, Integer earlyLeaveThresholdMinutes,
        Boolean needGps, String status, LocalDateTime createTime, LocalDateTime updateTime,
        List<AttendanceGroupCommand.Scope> scopes, List<AttendanceGroupCommand.Point> points
) {
}
