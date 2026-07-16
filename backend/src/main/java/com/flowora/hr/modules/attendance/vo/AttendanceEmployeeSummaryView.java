package com.flowora.hr.modules.attendance.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record AttendanceEmployeeSummaryView(
        @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
        String employeeNo,
        String name,
        @JsonSerialize(using = ToStringSerializer.class) Long departmentId,
        String departmentName,
        String employmentStatus
) { }
