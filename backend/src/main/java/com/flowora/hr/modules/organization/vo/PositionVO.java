package com.flowora.hr.modules.organization.vo;

import java.time.LocalDateTime;

public record PositionVO(
        Long id,
        String name,
        String sequence,
        Long departmentId,
        String departmentName,
        Long parentPositionId,
        String parentPositionName,
        String levelRange,
        Integer defaultProbation,
        String description,
        LocalDateTime createTime
) {
}
