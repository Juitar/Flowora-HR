package com.flowora.hr.modules.transfer.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record JobTransferReportCandidateVO(
        @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
        String employeeNo,
        String name,
        @JsonSerialize(using = ToStringSerializer.class) Long responsibleDepartmentId
) {}
