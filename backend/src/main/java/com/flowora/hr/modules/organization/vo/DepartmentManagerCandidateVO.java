package com.flowora.hr.modules.organization.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record DepartmentManagerCandidateVO(
        @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
        String employeeNo,
        String name,
        @JsonSerialize(using = ToStringSerializer.class) Long positionId,
        String positionName,
        String jobLevel
) {
}
