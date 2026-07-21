package com.flowora.hr.modules.transfer.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

/** Minimal, data-scope constrained employee data for the resignation form. */
public record ResignationCandidateVO(
        @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
        String employeeNo,
        String name,
        @JsonSerialize(using = ToStringSerializer.class) Long departmentId,
        String departmentName,
        Integer status
) {}
