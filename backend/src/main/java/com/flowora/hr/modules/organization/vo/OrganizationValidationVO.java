package com.flowora.hr.modules.organization.vo;

import java.util.List;

public record OrganizationValidationVO(
        boolean valid,
        List<DepartmentValidationItem> departments,
        List<PositionValidationItem> positions,
        String dataVersion
) {
}
