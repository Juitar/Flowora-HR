package com.flowora.hr.modules.organization.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record AttendanceDepartmentCandidateVO(
        @JsonSerialize(using = ToStringSerializer.class) Long departmentId,
        String departmentName,
        String status) {
}
