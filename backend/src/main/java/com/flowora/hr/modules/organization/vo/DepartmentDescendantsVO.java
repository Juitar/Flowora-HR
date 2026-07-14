package com.flowora.hr.modules.organization.vo;

import java.time.LocalDateTime;
import java.util.List;

public record DepartmentDescendantsVO(
        Long rootDepartmentId,
        List<Long> departmentIds,
        LocalDateTime effectiveTime,
        String dataVersion
) {
}
