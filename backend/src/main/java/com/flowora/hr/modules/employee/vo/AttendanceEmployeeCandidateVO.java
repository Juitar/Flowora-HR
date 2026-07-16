package com.flowora.hr.modules.employee.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record AttendanceEmployeeCandidateVO(
        @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
        String employeeNo, String name,
        @JsonSerialize(using = ToStringSerializer.class) Long departmentId,
        String departmentName, Integer status) {
}
