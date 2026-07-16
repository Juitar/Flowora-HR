package com.flowora.hr.modules.organization.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.time.LocalDateTime;

public record PositionVO(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        String name,
        String sequence,
        @JsonSerialize(using = ToStringSerializer.class) Long departmentId,
        String departmentName,
        @JsonSerialize(using = ToStringSerializer.class) Long parentPositionId,
        String parentPositionName,
        String levelRange,
        Integer defaultProbation,
        String description,
        LocalDateTime createTime
) {
}
