package com.flowora.hr.modules.organization.vo;

import java.util.List;

public record OrganizationSearchResultVO(
        Long nodeId,
        String nodeType,
        Long businessId,
        Long parentNodeId,
        String name,
        String employeeNo,
        String positionName,
        List<Long> ancestorNodeIds
) {
}
